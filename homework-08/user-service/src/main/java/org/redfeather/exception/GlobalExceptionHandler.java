
package org.redfeather.exception;

import org.redfeather.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Глобальный обработчик исключений REST API.
 * Преобразует исключения приложения в HTTP-ответы
 * с соответствующими статусами и сообщениями об ошибках.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Обрабатывает исключения, возникающие при передаче
     * некорректных аргументов.
     *
     * @param e исключение с описанием ошибки
     * @return ответ со статусом 400 Bad Request
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException e) {

        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(
                        HttpStatus.BAD_REQUEST.value(),
                        e.getMessage()
                ));
    }

    /**
     * Обрабатывает попытку использования уже существующего email.
     *
     * @param e исключение о конфликте адресов электронной почты
     * @return ответ со статусом 409 Conflict
     */
    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreadyExists(
            EmailAlreadyExistsException e) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        HttpStatus.CONFLICT.value(),
                        e.getMessage()
                ));
    }

    /**
     * Преобразует исключение ResponseStatusException
     * в HTTP-ответ с соответствующим статусом.
     *
     * @param e исключение, содержащее HTTP-статус и причину ошибки
     * @return ответ с информацией об ошибке
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(
            ResponseStatusException e) {

        return ResponseEntity
                .status(e.getStatusCode())
                .body(new ErrorResponse(
                        e.getStatusCode().value(),
                        e.getReason()
                ));
    }
}
