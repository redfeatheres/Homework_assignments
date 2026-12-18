package org.redfeather.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Обрабатывает недоступность микросервисов
 * и возвращает резервные ответы клиентам.
 */
@RestController
public class FallbackController {

    /**
     * Возвращает ответ при недоступности User Service.
     *
     * @return сообщение о временной недоступности сервиса
     */
    @RequestMapping("/fallback/users")
    public ResponseEntity<Map<String, String>> userServiceFallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "user-service",
                        "message", "User Service is temporarily unavailable"
                ));
    }
}