package org.redfeather.notification.config;

import org.redfeather.notification.event.UserOperation;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Конфигурация шаблонов уведомлений
 * для различных операций с пользователями.
 *
 * @param messages шаблоны уведомлений по типам операций
 */
@ConfigurationProperties(prefix = "app.notification")
public record NotificationProperties(
        Map<UserOperation, Message> messages
) {

    /**
     * Шаблон уведомления по электронной почте.
     *
     * @param subject тема письма
     * @param body текст письма
     */
    public record Message(
            String subject,
            String body
    ) {
    }
}
