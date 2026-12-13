package com.challenge.backend.calculation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.challenge.backend.common.GlobalExceptionHandler;
import com.challenge.backend.config.ClockConfig;
import com.challenge.backend.history.CallHistoryService;
import com.challenge.backend.percentage.PercentageUnavailableException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CalculationController.class)
@Import({GlobalExceptionHandler.class, ClockConfig.class})
class CalculationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CalculationService calculationService;

    @MockitoBean
    private CallHistoryService callHistoryService;

    @Test
    void returnsCalculationResult() throws Exception {
        when(calculationService.calculate(any(), any())).thenReturn(new CalculationResponse(
                new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("10"),
                new BigDecimal("10"), new BigDecimal("11")));

        mockMvc.perform(post("/api/v1/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"num1\": 5, \"num2\": 5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sum").value(10))
                .andExpect(jsonPath("$.percentage").value(10))
                .andExpect(jsonPath("$.result").value(11));
    }

    @Test
    void recordsSuccessfulCallInHistory() throws Exception {
        when(calculationService.calculate(any(), any())).thenReturn(new CalculationResponse(
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.TWO, BigDecimal.TEN, new BigDecimal("2.2")));

        mockMvc.perform(post("/api/v1/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"num1\": 1, \"num2\": 1}"))
                .andExpect(status().isOk());

        verify(callHistoryService, timeout(1000)).recordAsync(argThat(call ->
                call.endpoint().equals("/api/v1/calculations")
                        && call.httpMethod().equals("POST")
                        && call.parameters().contains("\"num1\": 1")
                        && call.statusCode() == 200
                        && call.responseBody().contains("\"result\":2.2")));
    }

    @Test
    void rejectsMissingNumber() throws Exception {
        mockMvc.perform(post("/api/v1/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"num1\": 5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details[0]").value("num2: num2 es obligatorio"));
    }

    @Test
    void rejectsInvalidJson() throws Exception {
        mockMvc.perform(post("/api/v1/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"num1\": \"abc\", \"num2\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo de la petición falta o no es un JSON válido"));
    }

    @Test
    void returnsServiceUnavailableWhenNoPercentageExists() throws Exception {
        when(calculationService.calculate(any(), any()))
                .thenThrow(new PercentageUnavailableException("No se pudo obtener el porcentaje", null));

        mockMvc.perform(post("/api/v1/calculations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"num1\": 5, \"num2\": 5}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.path").value("/api/v1/calculations"));
    }

    @Test
    void recordsFailedCallInHistory() throws Exception {
        when(calculationService.calculate(any(), any()))
                .thenThrow(new PercentageUnavailableException("No se pudo obtener el porcentaje", null));

        mockMvc.perform(post("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"num1\": 5, \"num2\": 5}"));

        verify(callHistoryService, timeout(1000)).recordAsync(argThat(call ->
                call.failed() && call.statusCode() == 503
                        && call.responseBody().contains("No se pudo obtener el porcentaje")));
    }

    @Test
    void rejectsUnsupportedMethod() throws Exception {
        mockMvc.perform(get("/api/v1/calculations"))
                .andExpect(status().isMethodNotAllowed());
    }
}
