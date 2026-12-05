package org.redfeather.event;

public record UserEvent(
        Long userId,
        UserOperation operation,
        String email
) {
}

