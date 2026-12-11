package com.challenge.backend.history;

import java.time.Instant;

/**
 * Datos de una llamada ya terminada, capturados en el hilo de la petición
 * para guardarlos después de forma asíncrona.
 */
public record CallRecord(
        Instant timestamp,
        String httpMethod,
        String endpoint,
        String parameters,
        int statusCode,
        String responseBody) {

    public boolean failed() {
        return statusCode >= 400;
    }
}
