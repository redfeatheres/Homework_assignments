package org.redfeather.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Настраивает логирование изменений состояния Circuit Breaker.
 */
@Configuration
public class CircuitBreakerConfig {

    private static final Logger log =
            LoggerFactory.getLogger(CircuitBreakerConfig.class);

    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory>
    circuitBreakerCustomizer() {
        return factory -> factory.addCircuitBreakerCustomizer(
                circuitBreaker -> circuitBreaker.getEventPublisher()
                        .onStateTransition(event ->
                                log.info("Circuit Breaker state: {}",
                                        event.getStateTransition())),
                "userServiceCircuitBreaker"
        );
    }
}