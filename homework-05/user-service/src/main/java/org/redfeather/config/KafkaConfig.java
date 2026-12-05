package org.redfeather.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userEventsTopic(
            @Value("${app.kafka.topic.user-events}") String name
    ) {
        return TopicBuilder
                .name(name)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
