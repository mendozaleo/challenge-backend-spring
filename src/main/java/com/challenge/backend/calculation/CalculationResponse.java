package com.challenge.backend.calculation;

import java.math.BigDecimal;

/**
 * @param sum        num1 + num2
 * @param percentage porcentaje aplicado (10 significa 10 %)
 * @param result     sum + sum * percentage / 100
 */
public record CalculationResponse(
        BigDecimal num1,
        BigDecimal num2,
        BigDecimal sum,
        BigDecimal percentage,
        BigDecimal result) {
}
