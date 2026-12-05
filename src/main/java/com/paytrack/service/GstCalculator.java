package com.paytrack.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class GstCalculator {

    public record TaxResult(BigDecimal cgst, BigDecimal sgst, BigDecimal igst) {}

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO_HUNDRED = new BigDecimal("200");

    /**
     * Design doc Section 4.2 ke hisaab se tax calculate karta hai.
     * Same state: CGST = SGST = round(base * (rate/2) / 100, 2)
     * Other state: IGST = round(base * rate / 100, 2)
     * Rounding: HALF_UP, 2 decimal places (Section 5).
     */
    public TaxResult calculate(BigDecimal taxableValue, BigDecimal taxRate, boolean sameState) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (sameState) {
            BigDecimal half = taxableValue.multiply(taxRate)
                    .divide(TWO_HUNDRED, 2, RoundingMode.HALF_UP);
            return new TaxResult(half, half, zero);
        }

        BigDecimal igst = taxableValue.multiply(taxRate)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return new TaxResult(zero, zero, igst);
    }
}