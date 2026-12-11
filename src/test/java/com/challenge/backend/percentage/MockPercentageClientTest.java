package com.challenge.backend.percentage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class MockPercentageClientTest {

    private final MockPercentageClient client = new MockPercentageClient(new PercentageProperties(
            Duration.ofMinutes(30), new PercentageProperties.Mock(new BigDecimal("10"), true)));

    @Test
    void returnsConfiguredValue() {
        assertThat(client.fetchPercentage()).isEqualByComparingTo("10");
    }

    @Test
    void failsWhenMarkedUnavailable() {
        client.configure(null, false);

        assertThatThrownBy(client::fetchPercentage).isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void changesValueAtRuntime() {
        client.configure(new BigDecimal("25"), null);

        assertThat(client.fetchPercentage()).isEqualByComparingTo("25");
    }
}
