package com.coinkeeper.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class BudgetMath {
    private BudgetMath() {}

    /** Usage (%) = Spent / Limit × 100, 2 знака. */
    public static BigDecimal percent(BigDecimal spent, BigDecimal limit) {
        if (limit == null || limit.signum() == 0) return BigDecimal.ZERO;
        return spent.multiply(BigDecimal.valueOf(100)).divide(limit, 2, RoundingMode.HALF_UP);
    }

    /** Пороги, которые достигнуты при данном проценте использования. */
    public static List<BigDecimal> reached(BigDecimal percent, List<BigDecimal> thresholds) {
        List<BigDecimal> out = new ArrayList<>();
        for (BigDecimal t : thresholds) if (percent.compareTo(t) >= 0) out.add(t);
        return out;
    }
}
