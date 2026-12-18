package org.redfeather.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Данные пользователя, возвращаемые REST API.
 *
 * @param id        уникальный идентификатор пользователя
 * @param name      имя пользователя
 * @param email     адрес электронной почты
 * @param age       возраст пользователя
 * @param createdAt дата и время создания пользователя
 */
@Relation(
        itemRelation = "user",
        collectionRelation = "users"
)
@Schema(description = "Информация о пользователе")
public record UserResponse(

        @Schema(
                description = "Идентификатор пользователя",
                example = "1"
        )
        Long id,

        @Schema(
                description = "Имя пользователя",
                example = "Alex"
        )
        String name,

        @Schema(
                description = "Адрес электронной почты",
                example = "alex@example.com"
        )
        String email,

        @Schema(
                description = "Возраст пользователя",
                example = "30"
        )
        Integer age,

        @Schema(
                description = "Дата и время создания пользователя",
                example = "2026-12-09T15:30:00"
        )
        LocalDateTime createdAt
) {
}