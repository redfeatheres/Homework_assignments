package org.redfeather.notification.service;

import org.redfeather.notification.event.UserOperation;

public interface NotificationService {

    /**
     * Отправляет уведомление на электронную почту пользователя.
     *
     * @param email адрес электронной почты получателя
     * @param operation тип выполненной операции
     * @throws IllegalArgumentException если переданы некорректные параметры
     */
    void sendNotification(String email, UserOperation operation);
}
