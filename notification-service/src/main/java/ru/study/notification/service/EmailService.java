package ru.study.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import ru.study.notification.entity.NotificationEntity;
import ru.study.notification.repository.NotificationRepository;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public static final String CREATE_TEXT =
            "Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан.";
    public static final String DELETE_TEXT =
            "Здравствуйте! Ваш аккаунт был удалён.";

    private final JavaMailSender mailSender;
    private final NotificationRepository repository;

    public EmailService(JavaMailSender mailSender, NotificationRepository repository) {
        this.mailSender = mailSender;
        this.repository = repository;
    }

    public void sendAndSave(String to, String subject, String text, String eventType) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        String status = "SENT";
        try {
            mailSender.send(message);
            log.info("Email sent to {} ({})", to, eventType);
        } catch (Exception ex) {
            status = "FAILED";
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
            repository.save(new NotificationEntity(to, eventType, subject, text, status));
            throw ex;
        }
        repository.save(new NotificationEntity(to, eventType, subject, text, status));
    }

    public void sendUserCreated(String email) {
        sendAndSave(email, "Аккаунт создан", CREATE_TEXT, "CREATE");
    }

    public void sendUserDeleted(String email) {
        sendAndSave(email, "Аккаунт удалён", DELETE_TEXT, "DELETE");
    }

    public void sendManual(String to, String subject, String text) {
        sendAndSave(to, subject, text, "MANUAL");
    }
}