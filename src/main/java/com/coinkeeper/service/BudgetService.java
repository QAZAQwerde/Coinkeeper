package com.coinkeeper.service;

import com.coinkeeper.analytics.BudgetMath;
import com.coinkeeper.database.Db;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Budget;
import com.coinkeeper.model.BudgetLimit;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.model.User;
import com.coinkeeper.repository.AlertRepository;
import com.coinkeeper.repository.BudgetRepository;
import com.coinkeeper.repository.TransactionRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Parse;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetService {
    public record CategoryUsage(BudgetLimit limit, BigDecimal spent, BigDecimal percent) { }

    public record BudgetUsage(Budget budget, BigDecimal spent, BigDecimal remaining, BigDecimal percent,
                              List<CategoryUsage> categories) { }

    private final BudgetRepository budgets = new BudgetRepository();
    private final TransactionRepository transactions = new TransactionRepository();
    private final AlertRepository alerts = new AlertRepository();
    private final CurrencyService currency = new CurrencyService();

    public List<BudgetUsage> list() {
        long uid = Session.userId();
        List<BudgetUsage> out = new ArrayList<>();
        for (Budget b : budgets.findAll(uid)) out.add(usage(b));
        return out;
    }

    public List<BudgetLimit> limits(long budgetId) { return budgets.limits(Session.userId(), budgetId); }

    /** Фактические расходы, остаток и % использования; расходы в других валютах — по сохранённым курсам. */
    public BudgetUsage usage(Budget b) {
        long uid = b.userId();
        List<Transaction> txs = transactions.between(uid, b.start(), b.end());
        BigDecimal total = BigDecimal.ZERO;
        Map<Long, BigDecimal> perCategory = new HashMap<>();
        for (Transaction t : txs) {
            if (t.type() != TxType.EXPENSE) continue;
            BigDecimal v = inBudgetCurrency(t, b.currency());
            total = total.add(v);
            perCategory.merge(t.categoryId(), v, BigDecimal::add);
        }
        List<CategoryUsage> cats = new ArrayList<>();
        for (BudgetLimit l : budgets.limits(uid, b.id())) {
            BigDecimal spent = perCategory.getOrDefault(l.categoryId(), BigDecimal.ZERO);
            cats.add(new CategoryUsage(l, spent, BudgetMath.percent(spent, l.amount())));
        }
        return new BudgetUsage(b, total, b.amount().subtract(total), BudgetMath.percent(total, b.amount()), cats);
    }

    private BigDecimal inBudgetCurrency(Transaction t, String budgetCurrency) {
        if (t.currency().equals(budgetCurrency)) return t.amount();
        if (t.baseCurrency().equals(budgetCurrency)) return t.amountBase();
        return currency.convert(t.amount(), t.currency(), budgetCurrency, t.day());
    }

    /** id == null — создание. categoryLimits: categoryId → лимит (только расходные категории). */
    public long save(Long id, String name, BigDecimal amount, String currencyCode, LocalDate start, LocalDate end,
                     Map<Long, BigDecimal> categoryLimits) {
        final long uid = Session.userId();
        final String n = Validators.required(name, "Название", 100);
        final BigDecimal total = Validators.positive(amount, "Лимит бюджета");
        final LocalDate s = Parse.date(start, "Начало");
        final LocalDate e = Parse.date(end, "Окончание");
        if (e.isBefore(s)) throw new AppException("Окончание не может быть раньше начала");
        if (currencyCode == null || !currency.exists(currencyCode)) throw new AppException("Выберите валюту бюджета");
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> en : categoryLimits.entrySet()) {
            sum = sum.add(Validators.positive(en.getValue(), "Лимит категории"));
        }
        if (sum.compareTo(total) > 0) throw new AppException("Сумма лимитов категорий превышает общий лимит бюджета");

        return Db.tx(() -> {
            long budgetId;
            if (id == null) {
                budgetId = budgets.insert(uid, n, total, currencyCode, s, e);
            } else {
                if (budgets.update(uid, id, n, total, currencyCode, s, e) == 0) throw new AppException("Бюджет не найден");
                budgetId = id;
                budgets.deleteLimits(uid, budgetId);
            }
            for (Map.Entry<Long, BigDecimal> en : categoryLimits.entrySet()) {
                budgets.insertLimit(uid, budgetId, en.getKey(), en.getValue());
            }
            recheckAlerts();
            return budgetId;
        });
    }

    public void delete(long id) {
        if (budgets.delete(Session.userId(), id) == 0) throw new AppException("Бюджет не найден");
    }

    /**
     * Smart Budget Alerts: для бюджетов, действующих сегодня, создаёт уведомления о достигнутых порогах
     * (без повторов — уникальный ключ в БД) и удаляет уведомления о порогах, которые после правки
     * или удаления операций уже не достигнуты.
     */
    public void recheckAlerts() {
        User u = Session.user();
        LocalDate today = DateUtil.today();
        List<BigDecimal> thresholds = u.thresholds();
        for (Budget b : budgets.overlapping(u.id(), today, today)) {
            BudgetUsage us;
            try {
                us = usage(b);
            } catch (AppException missingRate) {
                continue;   // нет курса — не можем оценить бюджет, уведомления не трогаем
            }
            alerts.deleteAbove(u.id(), b.id(), us.percent());
            for (BigDecimal th : BudgetMath.reached(us.percent(), thresholds)) {
                String key = "BUDGET:" + b.id() + ":" + b.start() + ":" + th.stripTrailingZeros().toPlainString();
                String msg = String.format("Бюджет «%s»: использовано %s%% (порог %s%%)", b.name(),
                        us.percent().stripTrailingZeros().toPlainString(), th.stripTrailingZeros().toPlainString());
                alerts.insertIfAbsent(u.id(), b.id(), "BUDGET_THRESHOLD", th, msg, key);
            }
        }
    }
}
