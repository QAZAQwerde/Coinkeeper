package com.coinkeeper.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HealthCalculatorTest {
    private static BigDecimal b(String s) { return new BigDecimal(s); }

    @Test void savingsRateScale() {
        assertEquals(50.0, HealthCalculator.savings(BigDecimal.ZERO, BigDecimal.ZERO));     // нет доходов → нейтрально
        assertEquals(0.0, HealthCalculator.savings(b("100"), b("120")));                       // трата больше дохода
        assertEquals(50.0, HealthCalculator.savings(b("100"), b("90")), 0.001);              // 10% → 50
        assertEquals(100.0, HealthCalculator.savings(b("100"), b("50")));                      // ≥20% → 100
    }

    @Test void budgetDiscipline() {
        assertEquals(50.0, HealthCalculator.budgets(List.of()));
        assertEquals(100.0, HealthCalculator.budgets(List.of(b("60"))));
        assertEquals(80.0, HealthCalculator.budgets(List.of(b("90"))), 0.001);
        assertEquals(40.0, HealthCalculator.budgets(List.of(b("110"))), 0.001);
    }

    @Test void stabilityNeedsHistory() {
        assertEquals(50.0, HealthCalculator.stability(List.of(b("100"))));
        assertEquals(100.0, HealthCalculator.stability(List.of(b("100"), b("100"), b("100"))), 0.001);
        assertTrue(HealthCalculator.stability(List.of(b("10"), b("300"))) < 30);
    }

    @Test void goalsAverageAndCap() {
        assertEquals(50.0, HealthCalculator.goals(List.of()));
        assertEquals(75.0, HealthCalculator.goals(List.of(b("50"), b("150"))), 0.001);
    }

    @Test void totalUsesDocumentedWeights() {
        assertEquals(100, HealthCalculator.total(100, 100, 100, 100));
        assertEquals(0, HealthCalculator.total(0, 0, 0, 0));
        // 0.35*80 + 0.30*60 + 0.20*40 + 0.15*20 = 28 + 18 + 8 + 3 = 57
        assertEquals(57, HealthCalculator.total(80, 60, 40, 20));
    }
}
