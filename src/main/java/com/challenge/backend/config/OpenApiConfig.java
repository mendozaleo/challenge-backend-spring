package com.challenge.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI challengeOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Challenge Backend API")
                .version("1.0.0")
                .description("Suma con porcentaje dinámico, caché del porcentaje e historial de llamadas."));
    }
}
