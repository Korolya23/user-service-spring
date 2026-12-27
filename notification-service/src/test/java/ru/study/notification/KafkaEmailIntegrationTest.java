package ru.study.notification;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.DescribeTopicsResult;
import org.apache.kafka.clients.admin.TopicDescription;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import ru.study.notification.dto.UserEvent;
import ru.study.notification.repository.NotificationRepository;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class KafkaEmailIntegrationTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("apache/kafka:4.0.0"));

    // Testcontainers 2.x: PostgreSQLContainer без type-параметра
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.consumer.group-id",
                () -> "notification-test-" + UUID.randomUUID());
        registry.add("spring.kafka.consumer.auto-offset-reset", () -> "earliest");
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> ServerSetupTest.SMTP.getPort());
        registry.add("spring.mail.properties.mail.smtp.auth", () -> "false");
        registry.add("spring.mail.properties.mail.smtp.starttls.enable", () -> "false");
        registry.add("spring.kafka.producer.key-serializer",
                () -> "org.apache.kafka.common.serialization.StringSerializer");
        registry.add("spring.kafka.producer.value-serializer",
                () -> "org.springframework.kafka.support.serializer.JacksonJsonSerializer");
    }

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private KafkaTemplate<String, UserEvent> kafkaTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @BeforeEach
    void waitForKafkaReady() throws Exception {
        for (MessageListenerContainer container : registry.getListenerContainers()) {
            ContainerTestUtils.waitForAssignment(container, 1);
        }
        waitForTopicReady("user-events");
    }

    private void waitForTopicReady(String topic) throws Exception {
        Map<String, Object> adminProps = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()
        );
        try (AdminClient admin = AdminClient.create(adminProps)) {
            long deadline = System.currentTimeMillis() + 30_000;
            while (System.currentTimeMillis() < deadline) {
                DescribeTopicsResult result = admin.describeTopics(List.of(topic));
                // Kafka 4.x: allTopicNames() возвращает KafkaFuture<Map<String, TopicDescription>>
                Map<String, TopicDescription> descriptions =
                        result.allTopicNames().get(5, TimeUnit.SECONDS);
                TopicDescription description = descriptions.get(topic);
                if (description != null
                        && description.partitions().stream().allMatch(p -> p.leader() != null)) {
                    return;
                }
                Thread.sleep(500);
            }
            throw new IllegalStateException("Topic '" + topic + "' did not get a leader in time");
        }
    }

    @Test
    void shouldSendCreateEmailAndPersistRecord() throws Exception {
        UserEvent event = new UserEvent(UserEvent.EventType.CREATE, "ivan@gmail.com");
        kafkaTemplate.send("user-events", event.getEmail(), event);

        assertThat(greenMail.waitForIncomingEmail(30_000, 1)).isTrue();

        MimeMessage[] messages = greenMail.getReceivedMessages();
        assertThat(messages).hasSize(1);
        assertThat(extractBody(messages[0]))
                .contains("Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан.");
        assertThat(messages[0].getAllRecipients()[0].toString()).isEqualTo("ivan@gmail.com");

        // Ждём, пока listener-поток успеет сохранить запись в БД
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() ->
                        assertThat(notificationRepository.findAllByEmail("ivan@gmail.com"))
                                .hasSize(1)
                                .first()
                                .satisfies(n -> {
                                    assertThat(n.getEventType()).isEqualTo("CREATE");
                                    assertThat(n.getStatus()).isEqualTo("SENT");
                                }));
    }

    @Test
    void shouldSendDeleteEmailAndPersistRecord() throws Exception {
        UserEvent event = new UserEvent(UserEvent.EventType.DELETE, "maria@gmail.com");
        kafkaTemplate.send("user-events", event.getEmail(), event);

        assertThat(greenMail.waitForIncomingEmail(30_000, 1)).isTrue();

        MimeMessage[] messages = greenMail.getReceivedMessages();
        assertThat(messages).hasSize(1);
        assertThat(extractBody(messages[0]))
                .contains("Здравствуйте! Ваш аккаунт был удалён.");
        assertThat(messages[0].getAllRecipients()[0].toString()).isEqualTo("maria@gmail.com");

        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() ->
                        assertThat(notificationRepository.findAllByEmail("maria@gmail.com"))
                                .hasSize(1));
    }

    private String extractBody(MimeMessage message) {
        String body = GreenMailUtil.getBody(message);
        String stripped = body.replaceAll("\\s", "");
        if (stripped.length() >= 4 && stripped.length() % 4 == 0
                && stripped.matches("^[A-Za-z0-9+/]+={0,2}$")) {
            try {
                return new String(Base64.getDecoder().decode(stripped), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return body;
    }
}