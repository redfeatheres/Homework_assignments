package org.redfeather.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Конфигурация топиков Kafka.
 */
@Configuration
public class KafkaConfig {

    /**
     * Создаёт описание топика для публикации событий о пользователях.
     *
     * @param name название топика
     * @param partitions количество партиций
     * @param replicas коэффициент репликации
     * @return описание топика Kafka
     */
    @Bean
    public NewTopic userEventsTopic(
            @Value("${app.kafka.topic.user-events}") String name,
            @Value("${app.kafka.topic.partitions}") int partitions,
            @Value("${app.kafka.topic.replicas}") int replicas
    ) {
        return TopicBuilder
                .name(name)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}
