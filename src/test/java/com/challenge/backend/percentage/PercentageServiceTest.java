package com.challenge.backend.percentage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PercentageServiceTest {

    private static final Duration TTL = Duration.ofMinutes(30);

    @Mock
    private PercentageClient client;

    private MutableClock clock;
    private PercentageService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T10:00:00Z"));
        PercentageProperties properties = new PercentageProperties(TTL,
                new PercentageProperties.Mock(BigDecimal.TEN, true));
        service = new PercentageService(client, properties, clock);
    }

    @Test
    void fetchesPercentageFromExternalServiceOnFirstCall() {
        when(client.fetchPercentage()).thenReturn(new BigDecimal("10"));

        assertThat(service.getCurrentPercentage()).isEqualByComparingTo("10");
        verify(client, times(1)).fetchPercentage();
    }

    @Test
    void reusesCachedPercentageWithinThirtyMinutes() {
        when(client.fetchPercentage()).thenReturn(new BigDecimal("10"));

        service.getCurrentPercentage();
        clock.advance(TTL.minusSeconds(1));
        BigDecimal second = service.getCurrentPercentage();

        assertThat(second).isEqualByComparingTo("10");
        verify(client, times(1)).fetchPercentage();
    }

    @Test
    void refreshesPercentageAfterThirtyMinutes() {
        when(client.fetchPercentage()).thenReturn(new BigDecimal("10"), new BigDecimal("15"));

        service.getCurrentPercentage();
        clock.advance(TTL);
        BigDecimal refreshed = service.getCurrentPercentage();

        assertThat(refreshed).isEqualByComparingTo("15");
        verify(client, times(2)).fetchPercentage();
    }

    @Test
    void usesLastKnownPercentageWhenExternalServiceFails() {
        when(client.fetchPercentage())
                .thenReturn(new BigDecimal("10"))
                .thenThrow(new ExternalServiceException("caído"));

        service.getCurrentPercentage();
        clock.advance(TTL.plusMinutes(5));

        assertThat(service.getCurrentPercentage()).isEqualByComparingTo("10");
    }

    @Test
    void keepsUsingLastKnownPercentageWhileExternalServiceStaysDown() {
        when(client.fetchPercentage())
                .thenReturn(new BigDecimal("10"))
                .thenThrow(new ExternalServiceException("caído"));

        service.getCurrentPercentage();
        clock.advance(TTL);
        service.getCurrentPercentage();
        clock.advance(TTL);

        assertThat(service.getCurrentPercentage()).isEqualByComparingTo("10");
    }

    @Test
    void retriesExternalServiceOnEveryCallWhileItIsDown() {
        when(client.fetchPercentage())
                .thenReturn(new BigDecimal("10"))
                .thenThrow(new ExternalServiceException("caído"))
                .thenReturn(new BigDecimal("20"));

        service.getCurrentPercentage();
        clock.advance(TTL);
        assertThat(service.getCurrentPercentage()).isEqualByComparingTo("10");
        assertThat(service.getCurrentPercentage()).isEqualByComparingTo("20");
    }

    @Test
    void throwsWhenExternalServiceFailsAndNothingIsCached() {
        ExternalServiceException cause = new ExternalServiceException("caído");
        when(client.fetchPercentage()).thenThrow(cause);

        assertThatThrownBy(() -> service.getCurrentPercentage())
                .isInstanceOf(PercentageUnavailableException.class)
                .hasCause(cause);
    }

    @Test
    void treatsEmptyResponseAsFailure() {
        when(client.fetchPercentage()).thenReturn(null);

        assertThatThrownBy(() -> service.getCurrentPercentage())
                .isInstanceOf(PercentageUnavailableException.class);
    }

    @Test
    void doesNotCallExternalServiceUntilNeeded() {
        verify(client, never()).fetchPercentage();
    }
}
