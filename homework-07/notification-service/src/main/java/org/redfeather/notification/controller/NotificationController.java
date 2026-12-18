package org.redfeather.notification.controller;

import jakarta.validation.Valid;
import org.redfeather.notification.dto.NotificationRequest;
import org.redfeather.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<Void> postNotification(
            @Valid @RequestBody NotificationRequest request) {

        notificationService.sendNotification(
                request.email(),
                request.operation());

        return ResponseEntity.noContent().build();
    }
}
