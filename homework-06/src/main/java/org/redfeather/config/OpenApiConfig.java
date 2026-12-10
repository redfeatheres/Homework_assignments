package org.redfeather.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация документации REST API.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Создаёт описание API для управления пользователями.
     *
     * @return конфигурация OpenAPI
     */
    @Bean
    public OpenAPI userServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("User Service API")
                        .version("1.0")
                        .description(
                                "REST API для создания, получения, " +
                                        "обновления и удаления пользователей."
                        ));
    }
}
