package com.challenge.backend.calculation;

import com.challenge.backend.common.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/calculations")
@Tag(name = "Cálculo", description = "Suma con porcentaje dinámico")
public class CalculationController {

    private final CalculationService calculationService;

    public CalculationController(CalculationService calculationService) {
        this.calculationService = calculationService;
    }

    @PostMapping
    @Operation(summary = "Suma num1 y num2 y aplica el porcentaje del servicio externo")
    @ApiResponse(responseCode = "200", description = "Cálculo realizado")
    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "503", description = "Servicio externo caído y sin porcentaje guardado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CalculationResponse calculate(@Valid @RequestBody CalculationRequest request) {
        return calculationService.calculate(request.num1(), request.num2());
    }
}
