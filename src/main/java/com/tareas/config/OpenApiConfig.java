package com.tareas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI tasksOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API de Tareas")
                .version("1.0.0")
                .description("CRUD de tareas con Spring Boot, JPA y PostgreSQL. Los errores siempre tienen "
                        + "la forma { \"error\": \"mensaje\" }."));
    }
}
