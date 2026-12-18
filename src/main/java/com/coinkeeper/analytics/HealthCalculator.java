package com.coinkeeper.analytics;

import java.math.BigDecimal;
import java.util.List;

/**
 * Financial Health Score = 0.35·S + 0.30·B + 0.20·E + 0.15·G  (каждая составляющая 0..100).
 * Если данных недостаточно (нет доходов / бюджетов / целей / истории) — нейтральные 50 баллов.
 * Это условная аналитическая метрика приложения, а не оценка кредитоспособности.
 */
public final class HealthCalculator {
    public static final double NEUTRAL = 50.0;
    public static final double W_SAVINGS = 0.35, W_BUDGET = 0.30, W_STABILITY = 0.20, W_GOALS = 0.15;

    private HealthCalculator() {}

    /** Savings Rate: 0% и ниже → 0, 20% и выше → 100, между — линейно. */
    public static double savings(BigDecimal income, BigDecimal expense) {
        if (income == null || income.signum() <= 0) return NEUTRAL;
        double rate = income.subtract(expense).doubleValue() / income.doubleValue();
        return clamp(rate / 0.20 * 100.0);
    }

    /** Budget Discipline: по каждому бюджету ≤80% → 100; 80..100% → 100..60; >100% → падает на 2 балла за 1%. */
    public static double budgets(List<BigDecimal> usagePercents) {
        if (usagePercents.isEmpty()) return NEUTRAL;
        double sum = 0;
        for (BigDecimal p : usagePercents) {
            double u = p.doubleValue();
            double s;
            if (u <= 80) s = 100;
            else if (u <= 100) s = 100 - (u - 80) * 2;
            else s = 60 - (u - 100) * 2;
            sum += clamp(s);
        }
        return sum / usagePercents.size();
    }

    /** Expense Stability: 100·(1 − CV), CV = σ/μ месячных расходов; нужно минимум 2 месяца. */
    public static double stability(List<BigDecimal> monthlyExpenses) {
        if (monthlyExpenses.size() < 2) return NEUTRAL;
        double mean = monthlyExpenses.stream().mapToDouble(BigDecimal::doubleValue).average().orElse(0);
        if (mean <= 0) return NEUTRAL;
        double var = monthlyExpenses.stream().mapToDouble(v -> Math.pow(v.doubleValue() - mean, 2)).sum()
                / monthlyExpenses.size();
        double cv = Math.sqrt(var) / mean;
        return clamp(100.0 * (1.0 - Math.min(1.0, cv)));
    }

    /** Goal Progress: средний процент активных целей (каждый ограничен 100). */
    public static double goals(List<BigDecimal> progressPercents) {
        if (progressPercents.isEmpty()) return NEUTRAL;
        return progressPercents.stream().mapToDouble(p -> clamp(p.doubleValue())).average().orElse(NEUTRAL);
    }

    public static int total(double s, double b, double e, double g) {
        return (int) Math.round(clamp(W_SAVINGS * s + W_BUDGET * b + W_STABILITY * e + W_GOALS * g));
    }

    private static double clamp(double v) { return Math.max(0, Math.min(100, v)); }
}
