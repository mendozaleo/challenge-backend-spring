package com.challenge.backend.calculation;

import com.challenge.backend.percentage.PercentageService;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class CalculationService {

    private final PercentageService percentageService;

    public CalculationService(PercentageService percentageService) {
        this.percentageService = percentageService;
    }

    public CalculationResponse calculate(BigDecimal num1, BigDecimal num2) {
        BigDecimal sum = num1.add(num2);
        BigDecimal percentage = percentageService.getCurrentPercentage();
        // movePointLeft(2) divide entre 100 sin pérdida de precisión.
        BigDecimal result = sum.add(sum.multiply(percentage).movePointLeft(2));
        return new CalculationResponse(num1, num2, sum, percentage, result);
    }
}
