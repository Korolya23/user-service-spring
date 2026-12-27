package ru.study.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class EmailRequest {

    @NotBlank(message = "Email получателя обязателен")
    @Email(message = "Некорректный формат email")
    private String to;

    @NotBlank(message = "Тема письма обязательна")
    private String subject;

    @NotBlank(message = "Текст письма обязателен")
    private String text;

    public EmailRequest() {}

    public EmailRequest(String to, String subject, String text) {
        this.to = to;
        this.subject = subject;
        this.text = text;
    }

    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}