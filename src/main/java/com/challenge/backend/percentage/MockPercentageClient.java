package com.challenge.backend.percentage;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Simula el servicio externo con un valor fijo. Su disponibilidad y su valor se pueden cambiar
 * en caliente (ver {@link MockPercentageController}) para probar la caché y el respaldo.
 */
@Component
public class MockPercentageClient implements PercentageClient {

    private static final Logger log = LoggerFactory.getLogger(MockPercentageClient.class);

    private final AtomicReference<BigDecimal> value;
    private final AtomicBoolean available;

    public MockPercentageClient(PercentageProperties properties) {
        this.value = new AtomicReference<>(properties.mock().value());
        this.available = new AtomicBoolean(properties.mock().available());
    }

    @Override
    public BigDecimal fetchPercentage() {
        if (!available.get()) {
            log.warn("Servicio externo de porcentaje simulado: no disponible");
            throw new ExternalServiceException("El servicio externo de porcentaje no está disponible");
        }
        return value.get();
    }

    public MockState configure(BigDecimal newValue, Boolean newAvailable) {
        if (newValue != null) {
            value.set(newValue);
        }
        if (newAvailable != null) {
            available.set(newAvailable);
        }
        return state();
    }

    public MockState state() {
        return new MockState(value.get(), available.get());
    }

    public record MockState(BigDecimal value, boolean available) {
    }
}
