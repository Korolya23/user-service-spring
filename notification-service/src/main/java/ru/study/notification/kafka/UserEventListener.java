package ru.study.notification.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.study.notification.dto.UserEvent;
import ru.study.notification.service.EmailService;

@Component
public class UserEventListener {

    private static final Logger log = LoggerFactory.getLogger(UserEventListener.class);

    private final EmailService emailService;

    public UserEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @KafkaListener(topics = "user-events", groupId = "notification-group")
    public void handleUserEvent(UserEvent event) {
        log.info("Kafka event received: {} / {}", event.getEventType(), event.getEmail());
        if (event.getEventType() == UserEvent.EventType.CREATE) {
            emailService.sendUserCreated(event.getEmail());
        } else if (event.getEventType() == UserEvent.EventType.DELETE) {
            emailService.sendUserDeleted(event.getEmail());
        }
    }
}