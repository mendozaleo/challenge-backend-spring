package com.challenge.backend.percentage;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

/**
 * Permite controlar el servicio externo simulado para probar la caché y los fallos sin reiniciar.
 * No forma parte de la API de negocio, por eso vive fuera de {@code /api} y no se registra en el historial.
 */
@RestController
@RequestMapping("/mock/percentage-service")
@Tag(name = "Servicio externo simulado", description = "Controla el mock del servicio de porcentaje")
public class MockPercentageController {

    private final MockPercentageClient client;

    public MockPercentageController(MockPercentageClient client) {
        this.client = client;
    }

    @GetMapping
    @Operation(summary = "Ver el estado del servicio simulado")
    public MockPercentageClient.MockState state() {
        return client.state();
    }

    @PutMapping
    @Operation(summary = "Cambiar el valor o la disponibilidad del servicio simulado")
    public MockPercentageClient.MockState configure(@Valid @RequestBody MockConfigRequest request) {
        return client.configure(request.value(), request.available());
    }

    public record MockConfigRequest(@DecimalMin("0") BigDecimal value, Boolean available) {
    }
}
