package com.paytrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class GstCalculatorTest {

    private final GstCalculator calculator = new GstCalculator();

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    @Test
    void sameStateSplitsIntoCgstAndSgst() {
        // base 900, rate 18%, same state -> CGST 81, SGST 81
        var result = calculator.calculate(new BigDecimal("900.00"), new BigDecimal("18"), true);
        assertMoney("81.00", result.cgst());
        assertMoney("81.00", result.sgst());
        assertMoney("0.00", result.igst());
    }

    @Test
    void otherStateUsesIgst() {
        // base 900, rate 18%, other state -> IGST 162
        var result = calculator.calculate(new BigDecimal("900.00"), new BigDecimal("18"), false);
        assertMoney("162.00", result.igst());
        assertMoney("0.00", result.cgst());
        assertMoney("0.00", result.sgst());
    }

    @Test
    void mixedRatesSumCorrectly() {
        // Line A: 1000 @ 5% -> tax 50
        // Line B: 1000 @ 18% -> tax 180
        var lineA = calculator.calculate(new BigDecimal("1000.00"), new BigDecimal("5"), true);
        var lineB = calculator.calculate(new BigDecimal("1000.00"), new BigDecimal("18"), true);

        BigDecimal taxTotal = lineA.cgst().add(lineA.sgst()).add(lineA.igst())
                .add(lineB.cgst()).add(lineB.sgst()).add(lineB.igst());
        assertMoney("230.00", taxTotal);

        BigDecimal taxableTotal = new BigDecimal("2000.00");
        assertMoney("2230.00", taxableTotal.add(taxTotal));
    }
}
