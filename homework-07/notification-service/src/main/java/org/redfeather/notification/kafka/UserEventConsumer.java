package org.redfeather.notification.kafka;

import org.redfeather.notification.event.UserEvent;
import org.redfeather.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserEventConsumer {
    private static final Logger log =
            LoggerFactory.getLogger(UserEventConsumer.class);
    private final NotificationService notificationService;

    public UserEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.topic.user-events}")
    public void listen(UserEvent event) {
        log.info(
                "Received user event. ID : {}, operation: {}",
                event.userId(),
                event.operation()
        );

        notificationService.sendNotification(
                event.email(),
                event.operation()
        );
    }
}
