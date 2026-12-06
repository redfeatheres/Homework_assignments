package org.redfeather.notification.service;

import org.redfeather.notification.event.UserOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    private final MailSender mailSender;
    private final String fromEmail;

    public NotificationService(
            MailSender mailSender,
            @Value("${app.mail.from}") String fromEmail
    ) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    public void sendNotification(
            String email,
            UserOperation operation
    ) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be null or blank");
        }
        if (operation == null) {
            throw new IllegalArgumentException(
                    "Operation cannot be null");
        }

        SimpleMailMessage message = new SimpleMailMessage();

        String subject = switch (operation) {
            case CREATED -> "Account CREATED";
            case DELETED -> "Account DELETED";
        };
        String body = switch (operation) {
            case CREATED ->
                    "Hello! Your account was succecefully CREATED.";
            case DELETED ->
                    "Hello! Your account was DELETED.";
        };

        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);

        log.info("Email notification sent. Operation: {}", operation);
    }
}
