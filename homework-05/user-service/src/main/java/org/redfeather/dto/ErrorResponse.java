package org.redfeather.dto;

public record ErrorResponse(
        int status,
        String message
) {
}
