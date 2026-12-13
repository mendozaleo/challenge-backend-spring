package com.challenge.backend.percentage;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param cacheTtl tiempo que un porcentaje obtenido se considera vigente.
 * @param mock     configuración inicial del servicio externo simulado.
 */
@ConfigurationProperties(prefix = "percentage")
public record PercentageProperties(
        @DefaultValue("30m") Duration cacheTtl,
        @DefaultValue Mock mock) {

    public record Mock(
            @DefaultValue("10") BigDecimal value,
            @DefaultValue("true") boolean available) {
    }
}
