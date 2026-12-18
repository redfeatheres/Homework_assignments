package org.redfeather.notification.service;

import org.redfeather.notification.config.NotificationProperties;
import org.redfeather.notification.event.UserOperation;
import org.springframework.stereotype.Component;

/**
 * Предоставляет шаблоны уведомлений
 * в зависимости от типа операции с пользователем.
 */
@Component
public class MessageService {

    private final NotificationProperties properties;

    public MessageService(NotificationProperties properties) {
        this.properties = properties;
    }

    /**
     * Возвращает шаблон уведомления для указанной операции.
     *
     * @param operation тип выполненной операции
     * @return шаблон уведомления
     * @throws IllegalStateException если шаблон отсутствует в конфигурации
     */
    public NotificationProperties.Message getMessage(
            UserOperation operation
    ) {
        NotificationProperties.Message message =
                properties.messages() == null
                        ? null
                        : properties.messages().get(operation);

        if (message == null) {
            throw new IllegalStateException(
                    "Notification message is not configured for operation: "
                            + operation
            );
        }
        return message;
    }
}
