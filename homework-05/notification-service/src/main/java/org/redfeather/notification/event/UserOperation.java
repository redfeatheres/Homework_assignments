package org.redfeather.notification.event;

/**
 * Перечисление поддерживаемых операций с пользователем,
 * при выполнении которых отправляется уведомление.
 */
public enum UserOperation {
    /**
     * Создание пользователя.
     */
    CREATED,

    /**
     * Удаление пользователя.
     */
    DELETED
}
