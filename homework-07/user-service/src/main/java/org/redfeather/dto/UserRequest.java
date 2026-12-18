package org.redfeather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Запрос на создание или обновление пользователя.
 *
 * @param name имя пользователя
 * @param email адрес электронной почты
 * @param age возраст пользователя
 */
@Schema(description = "Данные для создания или обновления пользователя")
public record UserRequest(

        @Schema(
                description = "Имя пользователя. Не должно быть пустым " +
                        "или состоять только из пробелов",
                example = "Alex",
                minLength = 1,
                maxLength = 256,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String name,

        @Schema(
                description = "Уникальный адрес электронной почты",
                example = "alex@example.com",
                format = "email",
                minLength = 1,
                maxLength = 256,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String email,

        @Schema(
                description = "Возраст пользователя",
                example = "30",
                minimum = "0",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer age
) {
}