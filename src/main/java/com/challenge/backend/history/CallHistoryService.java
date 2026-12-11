package com.challenge.backend.history;

import com.challenge.backend.common.PageResponse;
import com.challenge.backend.config.AsyncConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallHistoryService {

    private static final Logger log = LoggerFactory.getLogger(CallHistoryService.class);

    private final CallHistoryRepository repository;

    public CallHistoryService(CallHistoryRepository repository) {
        this.repository = repository;
    }

    /**
     * Guarda la llamada en un hilo aparte. Un fallo al guardar se registra en el log
     * y nunca afecta la respuesta que ya recibió el cliente.
     */
    @Async(AsyncConfig.HISTORY_EXECUTOR)
    public void recordAsync(CallRecord call) {
        try {
            repository.save(toEntity(call));
        } catch (RuntimeException ex) {
            log.error("No se pudo guardar el historial de {} {}", call.httpMethod(), call.endpoint(), ex);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<CallHistoryResponse> findAll(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(repository.findAll(pageRequest), CallHistoryResponse::from);
    }

    static CallHistory toEntity(CallRecord call) {
        String response = call.failed() ? null : call.responseBody();
        String error = call.failed() ? call.responseBody() : null;
        return new CallHistory(call.timestamp(), call.httpMethod(), call.endpoint(), call.parameters(),
                call.statusCode(), response, error);
    }
}
