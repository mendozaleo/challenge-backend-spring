package com.challenge.backend.calculation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CalculationRequest(
        @Schema(example = "5") @NotNull(message = "num1 es obligatorio") BigDecimal num1,
        @Schema(example = "5") @NotNull(message = "num2 es obligatorio") BigDecimal num2) {
}
