package com.challenge.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Permite que el frontend, servido desde otro origen, llame a la API y al servicio simulado.
 * Los orígenes permitidos se configuran con {@code CORS_ALLOWED_ORIGINS}, separados por comas.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public CorsConfig(@Value("${cors.allowed-origins:http://localhost:3000}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type");
        registry.addMapping("/mock/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "PUT")
                .allowedHeaders("Content-Type");
    }
}
