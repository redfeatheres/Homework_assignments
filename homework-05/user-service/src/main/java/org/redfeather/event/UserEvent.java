package org.redfeather.event;

/**
 * Событие об операции с пользователем,
 * публикуемое в Kafka для отправки уведомления.
 *
 * @param userId идентификатор пользователя
 * @param operation тип выполненной операции
 * @param email адрес электронной почты пользователя
 */
public record UserEvent(
        Long userId,
        UserOperation operation,
        String email
) {
}

