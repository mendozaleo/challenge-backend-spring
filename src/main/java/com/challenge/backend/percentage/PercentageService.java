package com.challenge.backend.percentage;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Entrega el porcentaje vigente.
 * <ul>
 *     <li>Si el último valor tiene menos de {@code percentage.cache-ttl} (30 minutos), se usa sin llamar al servicio.</li>
 *     <li>Si expiró, se consulta el servicio externo y se guarda el nuevo valor.</li>
 *     <li>Si el servicio falla, se usa el último valor guardado aunque haya expirado.</li>
 *     <li>Si falla y nunca hubo un valor, se lanza {@link PercentageUnavailableException}.</li>
 * </ul>
 */
@Service
public class PercentageService {

    private static final Logger log = LoggerFactory.getLogger(PercentageService.class);

    private final PercentageClient client;
    private final PercentageProperties properties;
    private final Clock clock;

    private volatile CachedPercentage lastKnown;

    public PercentageService(PercentageClient client, PercentageProperties properties, Clock clock) {
        this.client = client;
        this.properties = properties;
        this.clock = clock;
    }

    public BigDecimal getCurrentPercentage() {
        CachedPercentage cached = lastKnown;
        if (cached != null && isFresh(cached)) {
            return cached.value();
        }
        return refresh();
    }

    private synchronized BigDecimal refresh() {
        // Otro hilo pudo haber refrescado el valor mientras esperábamos el lock.
        CachedPercentage cached = lastKnown;
        if (cached != null && isFresh(cached)) {
            return cached.value();
        }
        try {
            BigDecimal fetched = client.fetchPercentage();
            if (fetched == null) {
                throw new ExternalServiceException("El servicio externo devolvió un porcentaje vacío");
            }
            lastKnown = new CachedPercentage(fetched, clock.instant());
            return fetched;
        } catch (RuntimeException ex) {
            if (cached != null) {
                log.warn("Falló el servicio externo; se usa el último porcentaje guardado ({}): {}",
                        cached.value(), ex.getMessage());
                return cached.value();
            }
            throw new PercentageUnavailableException(
                    "No se pudo obtener el porcentaje y no hay un valor guardado", ex);
        }
    }

    private boolean isFresh(CachedPercentage cached) {
        Instant expiresAt = cached.fetchedAt().plus(properties.cacheTtl());
        return clock.instant().isBefore(expiresAt);
    }

    private record CachedPercentage(BigDecimal value, Instant fetchedAt) {
    }
}
