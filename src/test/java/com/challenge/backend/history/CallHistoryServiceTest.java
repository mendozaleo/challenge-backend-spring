package com.challenge.backend.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.challenge.backend.common.PageResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CallHistoryServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private CallHistoryRepository repository;

    @InjectMocks
    private CallHistoryService service;

    @Test
    void storesResponseForSuccessfulCall() {
        service.recordAsync(new CallRecord(NOW, "POST", "/api/v1/calculations", "{}", 200, "{\"result\":11}"));

        ArgumentCaptor<CallHistory> captor = ArgumentCaptor.forClass(CallHistory.class);
        verify(repository).save(captor.capture());
        CallHistory saved = captor.getValue();
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getResponse()).isEqualTo("{\"result\":11}");
        assertThat(saved.getError()).isNull();
    }

    @Test
    void storesErrorForFailedCall() {
        service.recordAsync(new CallRecord(NOW, "POST", "/api/v1/calculations", "{}", 503, "{\"status\":503}"));

        ArgumentCaptor<CallHistory> captor = ArgumentCaptor.forClass(CallHistory.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getResponse()).isNull();
        assertThat(captor.getValue().getError()).isEqualTo("{\"status\":503}");
        assertThat(captor.getValue().getStatusCode()).isEqualTo(503);
    }

    @Test
    void neverPropagatesDatabaseErrors() {
        when(repository.save(any())).thenThrow(new DataAccessResourceFailureException("BD caída"));

        assertThatCode(() -> service.recordAsync(
                new CallRecord(NOW, "POST", "/api/v1/calculations", "{}", 200, "{}")))
                .doesNotThrowAnyException();
    }

    @Test
    void returnsNewestCallsFirst() {
        CallHistory entity = new CallHistory(NOW, "POST", "/api/v1/calculations", "{}", 200, "{}", null);
        when(repository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(entity),
                PageRequest.of(0, 10), 1));

        PageResponse<CallHistoryResponse> page = service.findAll(0, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(1);
    }
}
