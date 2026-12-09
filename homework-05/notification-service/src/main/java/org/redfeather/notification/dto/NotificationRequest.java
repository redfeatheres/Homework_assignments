package org.redfeather.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.redfeather.notification.event.UserOperation;

/**
 * Запрос на отправку уведомления по электронной почте
 * о выполненной операции с пользователем.
 *
 * @param email адрес электронной почты получателя
 * @param operation тип выполненной операции
 */
public record NotificationRequest(
        @NotBlank(message = "Email must not be blank")
        @Email(message = "Invalid email address format")
        String email,

        @NotNull(message = "User operation must not be null")
        UserOperation operation
) {
}
