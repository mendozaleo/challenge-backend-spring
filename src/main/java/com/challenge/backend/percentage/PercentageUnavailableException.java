package com.challenge.backend.percentage;

/**
 * El servicio externo falló y todavía no hay ningún porcentaje guardado que usar como respaldo.
 */
public class PercentageUnavailableException extends RuntimeException {

    public PercentageUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
