package org.redfeather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Информация об ошибке при обработке HTTP-запроса.
 *
 * @param status код HTTP-статуса
 * @param message описание ошибки
 */
@Schema(description = "Ответ при возникновении ошибки")
public record ErrorResponse(

        @Schema(description = "Код HTTP-статуса")
        int status,

        @Schema(description = "Сообщение об ошибке")
        String message
) {
}
