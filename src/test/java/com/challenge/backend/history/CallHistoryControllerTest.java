package com.challenge.backend.history;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.challenge.backend.common.GlobalExceptionHandler;
import com.challenge.backend.common.PageResponse;
import com.challenge.backend.config.ClockConfig;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CallHistoryController.class)
@Import({GlobalExceptionHandler.class, ClockConfig.class})
class CallHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CallHistoryService historyService;

    @Test
    void returnsRequestedPage() throws Exception {
        CallHistoryResponse item = new CallHistoryResponse(1L, Instant.parse("2026-01-01T10:00:00Z"), "POST",
                "/api/v1/calculations", "{\"num1\":5,\"num2\":5}", 200, "{\"result\":11}", null);
        when(historyService.findAll(1, 5)).thenReturn(new PageResponse<>(List.of(item), 1, 5, 6, 2));

        mockMvc.perform(get("/api/v1/history").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].endpoint").value("/api/v1/calculations"))
                .andExpect(jsonPath("$.content[0].status").value(200))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void usesDefaultPagination() throws Exception {
        when(historyService.findAll(0, 20)).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void rejectsPageSizeAboveLimit() throws Exception {
        mockMvc.perform(get("/api/v1/history").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsNonNumericPage() throws Exception {
        mockMvc.perform(get("/api/v1/history").param("page", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void doesNotRecordHistoryQueries() throws Exception {
        when(historyService.findAll(0, 20)).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/history")).andExpect(status().isOk());

        verify(historyService, never()).recordAsync(any());
    }
}
