package ru.study.notification.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.study.notification.dto.EmailRequest;
import ru.study.notification.dto.UserEvent;
import ru.study.notification.service.EmailService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final EmailService emailService;

    public NotificationController(EmailService emailService) {
        this.emailService = emailService;
    }

    /** Отдельное API: ручная отправка письма (тот же функционал, что через Kafka). */
    @PostMapping("/email")
    public ResponseEntity<Void> sendEmail(@Valid @RequestBody EmailRequest request) {
        emailService.sendManual(request.getTo(), request.getSubject(), request.getText());
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    /** Синхронный аналог Kafka-события — вызывается через Client из user-service. */
    @PostMapping("/user-event")
    public ResponseEntity<Void> sendUserEvent(@RequestBody UserEvent event) {
        if (event.getEventType() == UserEvent.EventType.CREATE) {
            emailService.sendUserCreated(event.getEmail());
        } else if (event.getEventType() == UserEvent.EventType.DELETE) {
            emailService.sendUserDeleted(event.getEmail());
        } else {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}