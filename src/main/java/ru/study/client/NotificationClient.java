package ru.study.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * "Client" со схемы: синхронный HTTP-вызов notification-service Controller.
 * Доступен как бин; в основном флоу не вызывается (чтобы не дублировать письма из Kafka).
 */
@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient restClient;

    public NotificationClient(RestClient.Builder builder,
                              @Value("${notification.service.url:http://localhost:8082}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public void sendUserEvent(String eventType, String email) {
        restClient.post()
                .uri("/api/notifications/user-event")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("eventType", eventType, "email", email))
                .retrieve()
                .toBodilessEntity();
        log.info("Called notification-service via HTTP: {} / {}", eventType, email);
    }
}