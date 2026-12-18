package com.coinkeeper.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BudgetAndGoalMathTest {
    @Test void shouldCalculateRemainingBudget() {
        BigDecimal remaining = new BigDecimal("50000").subtract(new BigDecimal("35000"));
        assertEquals(new BigDecimal("15000"), remaining);
    }

    @Test void budgetPercent() {
        assertEquals(new BigDecimal("70.00"), BudgetMath.percent(new BigDecimal("35000"), new BigDecimal("50000")));
        assertEquals(BigDecimal.ZERO, BudgetMath.percent(BigDecimal.TEN, BigDecimal.ZERO));
    }

    @Test void thresholdsReached() {
        var ths = List.of(new BigDecimal("70"), new BigDecimal("90"), new BigDecimal("100"));
        assertEquals(List.of(), BudgetMath.reached(new BigDecimal("69.99"), ths));
        assertEquals(2, BudgetMath.reached(new BigDecimal("95"), ths).size());
        assertEquals(3, BudgetMath.reached(new BigDecimal("100"), ths).size());
    }

    @Test void goalProgressAndRequiredSaving() {
        assertEquals(new BigDecimal("25.00"), GoalMath.percent(new BigDecimal("250"), new BigDecimal("1000")));
        assertEquals(new BigDecimal("100"), GoalMath.capped(new BigDecimal("140")));
        assertEquals(new BigDecimal("750"), GoalMath.remaining(new BigDecimal("250"), new BigDecimal("1000")));
        LocalDate today = LocalDate.of(2026, 1, 1);
        assertEquals(new BigDecimal("250.00"),
                GoalMath.requiredPerMonth(new BigDecimal("750"), today, today.plusDays(90)));
        assertNull(GoalMath.requiredPerMonth(BigDecimal.TEN, today, null));
        assertNull(GoalMath.requiredPerMonth(BigDecimal.TEN, today, today.minusDays(1)));
    }
}
