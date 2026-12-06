package org.redfeather.notification.event;

public record UserEvent(
        Long userId,
        UserOperation operation,
        String email
) {
}

