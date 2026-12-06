package org.redfeather.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.redfeather.notification.event.UserOperation;

public record NotificationRequest(
        @NotBlank @Email String email,
        @NotNull UserOperation operation
) {
}
