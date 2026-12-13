package com.challenge.backend.percentage;

import java.math.BigDecimal;

/**
 * Servicio externo que entrega el porcentaje a aplicar sobre la suma.
 */
public interface PercentageClient {

    /**
     * @return el porcentaje actual, por ejemplo {@code 10} para un 10 %.
     * @throws ExternalServiceException si el servicio no responde o responde algo inválido.
     */
    BigDecimal fetchPercentage();
}
