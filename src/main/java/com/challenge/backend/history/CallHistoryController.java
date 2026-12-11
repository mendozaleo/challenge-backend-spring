package com.challenge.backend.history;

import com.challenge.backend.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/history")
@Tag(name = "Historial", description = "Historial paginado de llamadas a la API")
public class CallHistoryController {

    private final CallHistoryService historyService;

    public CallHistoryController(CallHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    @Operation(summary = "Lista las llamadas registradas, de la más reciente a la más antigua")
    public PageResponse<CallHistoryResponse> findAll(
            @Parameter(description = "Número de página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "debe ser mayor o igual a 0") int page,
            @Parameter(description = "Elementos por página (1 a 100)")
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "debe ser mayor o igual a 1")
            @Max(value = 100, message = "debe ser menor o igual a 100") int size) {
        return historyService.findAll(page, size);
    }
}
