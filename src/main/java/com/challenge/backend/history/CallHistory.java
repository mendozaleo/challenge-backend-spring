package com.challenge.backend.history;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "call_history")
public class CallHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(nullable = false)
    private String endpoint;

    @Column(columnDefinition = "text")
    private String parameters;

    @Column(name = "status_code", nullable = false)
    private int statusCode;

    @Column(columnDefinition = "text")
    private String response;

    @Column(columnDefinition = "text")
    private String error;

    protected CallHistory() {
        // requerido por JPA
    }

    public CallHistory(Instant createdAt, String httpMethod, String endpoint, String parameters,
                       int statusCode, String response, String error) {
        this.createdAt = createdAt;
        this.httpMethod = httpMethod;
        this.endpoint = endpoint;
        this.parameters = parameters;
        this.statusCode = statusCode;
        this.response = response;
        this.error = error;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getParameters() {
        return parameters;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponse() {
        return response;
    }

    public String getError() {
        return error;
    }
}
