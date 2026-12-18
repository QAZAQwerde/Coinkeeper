package com.coinkeeper.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class GoalMath {
    private GoalMath() {}

    /** Progress (%) = Saved / Target × 100 (не ограничено сверху; для индикатора используйте capped). */
    public static BigDecimal percent(BigDecimal saved, BigDecimal target) {
        if (target.signum() == 0) return BigDecimal.ZERO;
        return saved.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal capped(BigDecimal percent) {
        return percent.min(BigDecimal.valueOf(100));
    }

    public static BigDecimal remaining(BigDecimal saved, BigDecimal target) {
        return target.subtract(saved).max(BigDecimal.ZERO);
    }

    /** Сколько откладывать в месяц, чтобы успеть к дедлайну; null — дедлайна нет или он прошёл. */
    public static BigDecimal requiredPerMonth(BigDecimal remaining, LocalDate today, LocalDate deadline) {
        if (deadline == null || !deadline.isAfter(today)) return null;
        long days = ChronoUnit.DAYS.between(today, deadline);
        long months = Math.max(1, (long) Math.ceil(days / 30.0));
        return remaining.divide(BigDecimal.valueOf(months), 2, RoundingMode.CEILING);
    }
}
