package com.coinkeeper.service;

import com.coinkeeper.analytics.HealthCalculator;
import com.coinkeeper.model.Budget;
import com.coinkeeper.model.GoalStatus;
import com.coinkeeper.repository.BudgetRepository;
import com.coinkeeper.security.Session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FinancialHealthService {
    public record Component(String title, int weightPercent, int value, String note) { }

    public record HealthReport(int score, Integer previousScore, List<Component> components, List<String> tips,
                               LocalDate from, LocalDate to, List<String> warnings) { }

    private final AnalyticsService analytics = new AnalyticsService();
    private final BudgetService budgetService = new BudgetService();
    private final GoalService goalService = new GoalService();
    private final BudgetRepository budgets = new BudgetRepository();

    private record Parts(double s, double b, double e, double g, boolean hasIncome, boolean hasBudgets,
                         boolean enoughHistory, boolean hasGoals) { }

    public HealthReport report(LocalDate from, LocalDate to) {
        Set<String> warnings = new LinkedHashSet<>();
        Parts cur = compute(from, to, warnings);
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate prevTo = from.minusDays(1);
        LocalDate prevFrom = prevTo.minusDays(days - 1);
        Parts prev = compute(prevFrom, prevTo, warnings);

        List<Component> comps = List.of(
                new Component("Норма сбережений", 35, round(cur.s), cur.hasIncome
                        ? "Доля доходов, оставшаяся после расходов. 20% и выше — максимум."
                        : "Нет доходов за период — нейтральные 50 баллов."),
                new Component("Дисциплина бюджета", 30, round(cur.b), cur.hasBudgets
                        ? "Насколько расходы укладываются в лимиты бюджетов периода."
                        : "Нет бюджетов за период — нейтральные 50 баллов."),
                new Component("Стабильность расходов", 20, round(cur.e), cur.enoughHistory
                        ? "Разброс месячных расходов за 6 предыдущих месяцев (меньше разброс — выше балл)."
                        : "Мало истории (нужно ≥ 2 месяцев с расходами) — нейтральные 50 баллов."),
                new Component("Прогресс целей", 15, round(cur.g), cur.hasGoals
                        ? "Средний прогресс активных целей накопления."
                        : "Нет активных целей — нейтральные 50 баллов."));

        List<String> tips = new ArrayList<>();
        if (cur.hasIncome && cur.s < 50) tips.add("Старайтесь откладывать не меньше 20% доходов: сократите необязательные расходы.");
        if (!cur.hasBudgets) tips.add("Создайте бюджет на месяц — он повышает контроль над расходами.");
        else if (cur.b < 70) tips.add("Вы близки к лимитам или превышаете их: пересмотрите бюджеты или категории расходов.");
        if (cur.enoughHistory && cur.e < 50) tips.add("Расходы сильно колеблются от месяца к месяцу: заранее планируйте крупные траты.");
        if (!cur.hasGoals) tips.add("Поставьте цель накопления — это добавляет баллов и мотивации.");
        else if (cur.g < 50) tips.add("Регулярно пополняйте цели: небольшие взносы каждый месяц лучше редких крупных.");
        if (tips.isEmpty()) tips.add("Отличные показатели — продолжайте в том же духе.");

        int score = HealthCalculator.total(cur.s, cur.b, cur.e, cur.g);
        int prevScore = HealthCalculator.total(prev.s, prev.b, prev.e, prev.g);
        return new HealthReport(score, prevScore, comps, tips, from, to, List.copyOf(warnings));
    }

    private Parts compute(LocalDate from, LocalDate to, Set<String> warnings) {
        long uid = Session.userId();
        var sum = analytics.summary(from, to, warnings);

        List<BigDecimal> usage = new ArrayList<>();
        for (Budget b : budgets.overlapping(uid, from, to)) {
            try {
                usage.add(budgetService.usage(b).percent());
            } catch (RuntimeException e) {
                warnings.add(e.getMessage());
            }
        }

        // 6 предыдущих ПОЛНЫХ месяцев до месяца периода — без искажения неполным текущим месяцем
        LocalDate histTo = to.withDayOfMonth(1).minusDays(1);
        LocalDate histFrom = histTo.minusMonths(5).withDayOfMonth(1);
        List<BigDecimal> monthlyExp = analytics.monthlyExpenses(histFrom, histTo, warnings);

        List<BigDecimal> goalPercents = goalService.list().stream()
                .filter(g -> g.goal().status() == GoalStatus.ACTIVE).map(GoalService.GoalProgress::percent).toList();

        return new Parts(HealthCalculator.savings(sum.income(), sum.expense()), HealthCalculator.budgets(usage),
                HealthCalculator.stability(monthlyExp), HealthCalculator.goals(goalPercents),
                sum.income().signum() > 0, !usage.isEmpty(), monthlyExp.size() >= 2, !goalPercents.isEmpty());
    }

    private static int round(double v) { return (int) Math.round(v); }
}
