package com.challenge.backend.history;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Captura cada llamada a la API (método, endpoint, parámetros y respuesta o error) y la
 * entrega a {@link CallHistoryService} para que la guarde de forma asíncrona.
 * Las consultas al propio historial y las peticiones preflight de CORS no se registran.
 */
@Component
public class CallHistoryFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(CallHistoryFilter.class);

    static final String API_PREFIX = "/api/";
    static final String HISTORY_PATH = "/api/v1/history";
    private static final int MAX_BODY_LENGTH = 10_000;
    private static final int MAX_ENDPOINT_LENGTH = 255;

    private final CallHistoryService historyService;
    private final Clock clock;

    public CallHistoryFilter(CallHistoryService historyService, Clock clock) {
        this.historyService = historyService;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith(API_PREFIX) || path.startsWith(HISTORY_PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cachedRequest = new ContentCachingRequestWrapper(request, MAX_BODY_LENGTH);
        var cachedResponse = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            String responseBody = asText(cachedResponse.getContentAsByteArray());
            cachedResponse.copyBodyToResponse();
            record(cachedRequest, cachedResponse.getStatus(), responseBody);
        }
    }

    private void record(ContentCachingRequestWrapper request, int status, String responseBody) {
        try {
            historyService.recordAsync(new CallRecord(
                    clock.instant(),
                    request.getMethod(),
                    truncate(request.getRequestURI(), MAX_ENDPOINT_LENGTH),
                    describeParameters(request),
                    status,
                    responseBody));
        } catch (RuntimeException ex) {
            // Si el pool está saturado se pierde el registro, pero nunca la respuesta al cliente.
            log.error("No se pudo encolar el historial de {} {}", request.getMethod(), request.getRequestURI(), ex);
        }
    }

    private static String describeParameters(ContentCachingRequestWrapper request) {
        String body = asText(request.getContentAsByteArray());
        String query = request.getQueryString();
        if (body != null && query != null) {
            return "query: " + query + ", body: " + body;
        }
        return body != null ? body : query;
    }

    private static String asText(byte[] content) {
        if (content.length == 0) {
            return null;
        }
        return truncate(new String(content, StandardCharsets.UTF_8), MAX_BODY_LENGTH);
    }

    private static String truncate(String text, int maxLength) {
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
