package org.redfeather.kafka;

import org.redfeather.event.UserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class UserEventProducer {

    private static final Logger log =
            LoggerFactory.getLogger(UserEventProducer.class);

    private final String topic;
    private final KafkaTemplate<String, UserEvent> kafkaTemplate;

    public UserEventProducer(
            @Value("${app.kafka.topic.user-events}") String topic,
            KafkaTemplate<String, UserEvent> kafkaTemplate
    ) {
        this.topic = topic;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(UserEvent event) {
        kafkaTemplate.send(
                topic, event.userId().toString(), event
        ).whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish user event. User ID: {}, operation: {}",
                        event.userId(), event.operation(), exception
                );
            } else {
                log.info(
                        "User event published. User ID: {}, operation: {}, partition: {}, offset: {}",
                        event.userId(),
                        event.operation(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset()
                );
            }
        });
    }
}
