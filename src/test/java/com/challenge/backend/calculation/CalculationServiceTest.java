package com.challenge.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.challenge.backend.percentage.PercentageService;
import com.challenge.backend.percentage.PercentageUnavailableException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CalculationServiceTest {

    @Mock
    private PercentageService percentageService;

    @InjectMocks
    private CalculationService calculationService;

    @Test
    void addsNumbersAndAppliesPercentage() {
        when(percentageService.getCurrentPercentage()).thenReturn(new BigDecimal("10"));

        CalculationResponse response = calculationService.calculate(new BigDecimal("5"), new BigDecimal("5"));

        assertThat(response.sum()).isEqualByComparingTo("10");
        assertThat(response.percentage()).isEqualByComparingTo("10");
        assertThat(response.result()).isEqualByComparingTo("11");
    }

    @ParameterizedTest
    @CsvSource({
            "5,     5,     10,   11",
            "0,     0,     10,   0",
            "-5,    2,     10,   -3.3",
            "1.5,   2.25,  10,   4.125",
            "100,   50,    0,    150",
            "100,   50,    12.5, 168.75"
    })
    void calculatesExpectedResult(String num1, String num2, String percentage, String expected) {
        when(percentageService.getCurrentPercentage()).thenReturn(new BigDecimal(percentage));

        CalculationResponse response = calculationService.calculate(new BigDecimal(num1), new BigDecimal(num2));

        assertThat(response.result()).isEqualByComparingTo(expected);
    }

    @Test
    void propagatesErrorWhenNoPercentageIsAvailable() {
        when(percentageService.getCurrentPercentage())
                .thenThrow(new PercentageUnavailableException("sin porcentaje", null));

        assertThatThrownBy(() -> calculationService.calculate(BigDecimal.ONE, BigDecimal.ONE))
                .isInstanceOf(PercentageUnavailableException.class);
    }
}
