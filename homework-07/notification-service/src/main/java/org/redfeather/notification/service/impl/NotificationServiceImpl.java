package org.redfeather.notification.service.impl;

import org.redfeather.notification.config.NotificationProperties;
import org.redfeather.notification.event.UserOperation;
import org.redfeather.notification.service.MessageService;
import org.redfeather.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

/**
 * Реализация сервиса отправки уведомлений
 * по электронной почте.
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final MailSender mailSender;
    private final MessageService messageService;
    private final String fromEmail;

    public NotificationServiceImpl(
            MailSender mailSender,
            MessageService messageService,
            @Value("${app.mail.from}") String fromEmail
    ) {
        this.mailSender = mailSender;
        this.messageService = messageService;
        this.fromEmail = fromEmail;
    }

    @Override
    public void sendNotification(
            String email,
            UserOperation operation
    ) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be null or blank"
            );
        }

        if (operation == null) {
            throw new IllegalArgumentException(
                    "Operation cannot be null"
            );
        }

        NotificationProperties.Message template =
                messageService.getMessage(operation);

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject(template.subject());
        message.setText(template.body());

        mailSender.send(message);

        log.info("Email notification sent. Operation: {}", operation);
    }
}