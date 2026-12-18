package com.coinkeeper.service;

import com.coinkeeper.analytics.Aggregator;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.AccountBalance;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.repository.AlertRepository;
import com.coinkeeper.repository.CategoryRepository;
import com.coinkeeper.repository.TransactionRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

public class AnalyticsService {
    public record Summary(BigDecimal income, BigDecimal expense, BigDecimal net) { }

    public record DashboardData(String baseCurrency, Summary summary, BigDecimal totalBalance,
                                Map<String, BigDecimal> expensesByCategory, Map<String, String> categoryColors,
                                TreeMap<YearMonth, BigDecimal[]> monthly, List<Transaction> recent,
                                List<BudgetService.BudgetUsage> budgets, List<GoalService.GoalProgress> goals,
                                List<String> warnings, int unreadAlerts, int accountCount) { }

    public record PeriodReport(String baseCurrency, Summary current, Summary previous,
                               Map<String, BigDecimal> expensesByCategory, Map<String, String> categoryColors,
                               TreeMap<YearMonth, BigDecimal[]> monthly, List<String> warnings) { }

    private final TransactionRepository transactions = new TransactionRepository();
    private final AccountRepository accounts = new AccountRepository();
    private final CategoryRepository categories = new CategoryRepository();
    private final AlertRepository alerts = new AlertRepository();
    private final CurrencyService currency = new CurrencyService();
    private final BudgetService budgetService = new BudgetService();
    private final GoalService goalService = new GoalService();

    /**
     * Сумма операции в ТЕКУЩЕЙ основной валюте. Если базовая валюта операции совпадает — берём сохранённую
     * сумму (история не переинтерпретируется), иначе конвертируем по курсу на дату операции.
     */
    BigDecimal inBase(Transaction t, String base) {
        if (t.baseCurrency().equals(base)) return t.amountBase();
        if (t.currency().equals(base)) return t.amount();
        return currency.convert(t.amount(), t.currency(), base, t.day());
    }

    Function<Transaction, BigDecimal> converter(String base, Set<String> warnings) {
        return t -> {
            try {
                return inBase(t, base);
            } catch (AppException e) {
                warnings.add(e.getMessage());
                return null;   // операция без курса пропускается и попадает в предупреждения
            }
        };
    }

    public Summary summary(LocalDate from, LocalDate to, Set<String> warnings) {
        String base = Session.user().baseCurrency();
        List<Transaction> txs = transactions.between(Session.userId(), from, to);
        var conv = converter(base, warnings);
        BigDecimal income = Aggregator.sum(txs, TxType.INCOME, conv);
        BigDecimal expense = Aggregator.sum(txs, TxType.EXPENSE, conv);
        return new Summary(income, expense, income.subtract(expense));
    }

    /** Расходы по месяцам для периода [from, to] — используется для оценки стабильности. */
    public List<BigDecimal> monthlyExpenses(LocalDate from, LocalDate to, Set<String> warnings) {
        String base = Session.user().baseCurrency();
        var map = Aggregator.monthly(transactions.between(Session.userId(), from, to), converter(base, warnings));
        return map.values().stream().map(v -> v[1]).filter(v -> v.signum() > 0).toList();
    }

    public DashboardData dashboard(LocalDate from, LocalDate to) {
        long uid = Session.userId();
        String base = Session.user().baseCurrency();
        Set<String> warnings = new LinkedHashSet<>();
        var conv = converter(base, warnings);

        List<Transaction> period = transactions.between(uid, from, to);
        BigDecimal income = Aggregator.sum(period, TxType.INCOME, conv);
        BigDecimal expense = Aggregator.sum(period, TxType.EXPENSE, conv);
        Map<String, BigDecimal> byCategory = Aggregator.expensesByCategory(period, conv);

        LocalDate sixMonthsAgo = to.minusMonths(5).withDayOfMonth(1);
        var monthly = Aggregator.monthly(transactions.between(uid, sixMonthsAgo, to), conv);

        BigDecimal total = BigDecimal.ZERO;
        List<AccountBalance> allAccounts = accounts.findAllWithBalance(uid);
        for (AccountBalance ab : allAccounts) {
            if (!ab.account().active()) continue;
            try {
                total = total.add(currency.convert(ab.balance(), ab.account().currency(), base, DateUtil.today()));
            } catch (AppException e) {
                warnings.add(e.getMessage());
            }
        }

        return new DashboardData(base, new Summary(income, expense, income.subtract(expense)), total, byCategory,
                colors(), monthly, transactions.recent(uid, 8), activeBudgets(), activeGoals(),
                List.copyOf(warnings), alerts.countUnread(uid), allAccounts.size());
    }

    public PeriodReport report(LocalDate from, LocalDate to) {
        long uid = Session.userId();
        String base = Session.user().baseCurrency();
        Set<String> warnings = new LinkedHashSet<>();
        var conv = converter(base, warnings);

        long days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate prevTo = from.minusDays(1);
        LocalDate prevFrom = prevTo.minusDays(days - 1);

        List<Transaction> cur = transactions.between(uid, from, to);
        BigDecimal ci = Aggregator.sum(cur, TxType.INCOME, conv), ce = Aggregator.sum(cur, TxType.EXPENSE, conv);
        Summary previous = summary(prevFrom, prevTo, warnings);
        var monthly = Aggregator.monthly(transactions.between(uid, to.minusMonths(11).withDayOfMonth(1), to), conv);
        return new PeriodReport(base, new Summary(ci, ce, ci.subtract(ce)), previous,
                Aggregator.expensesByCategory(cur, conv), colors(), monthly, List.copyOf(warnings));
    }

    private Map<String, String> colors() {
        Map<String, String> map = new HashMap<>();
        for (Category c : categories.findAll(Session.userId(), TxType.EXPENSE)) {
            if (c.color() != null) map.put(c.name(), c.color());
        }
        return map;
    }

    private List<BudgetService.BudgetUsage> activeBudgets() {
        LocalDate today = DateUtil.today();
        return budgetService.list().stream()
                .filter(u -> !u.budget().start().isAfter(today) && !u.budget().end().isBefore(today)).toList();
    }

    private List<GoalService.GoalProgress> activeGoals() {
        return goalService.list().stream()
                .filter(g -> g.goal().status() == com.coinkeeper.model.GoalStatus.ACTIVE).toList();
    }
}
