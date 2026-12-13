package com.challenge.backend.history;

import java.time.Instant;

public record CallHistoryResponse(
        Long id,
        Instant date,
        String method,
        String endpoint,
        String parameters,
        int status,
        String response,
        String error) {

    static CallHistoryResponse from(CallHistory entity) {
        return new CallHistoryResponse(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getHttpMethod(),
                entity.getEndpoint(),
                entity.getParameters(),
                entity.getStatusCode(),
                entity.getResponse(),
                entity.getError());
    }
}
