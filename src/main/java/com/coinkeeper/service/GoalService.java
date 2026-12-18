package com.coinkeeper.service;

import com.coinkeeper.analytics.GoalMath;
import com.coinkeeper.database.Db;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.FinancialGoal;
import com.coinkeeper.model.GoalContribution;
import com.coinkeeper.model.GoalStatus;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.repository.GoalRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Parse;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GoalService {
    public record GoalProgress(FinancialGoal goal, BigDecimal saved, BigDecimal remaining, BigDecimal percent,
                               BigDecimal requiredPerMonth) { }

    private final GoalRepository goals = new GoalRepository();
    private final AccountRepository accounts = new AccountRepository();
    private final CurrencyService currency = new CurrencyService();

    public List<GoalProgress> list() {
        long uid = Session.userId();
        List<GoalProgress> out = new ArrayList<>();
        for (FinancialGoal g : goals.findAll(uid)) out.add(progress(uid, g));
        return out;
    }

    private GoalProgress progress(long uid, FinancialGoal g) {
        BigDecimal saved = goals.saved(uid, g.id());
        BigDecimal remaining = GoalMath.remaining(saved, g.target());
        BigDecimal required = g.status() == GoalStatus.ACTIVE
                ? GoalMath.requiredPerMonth(remaining, DateUtil.today(), g.targetDate()) : null;
        return new GoalProgress(g, saved, remaining, GoalMath.percent(saved, g.target()), required);
    }

    public List<GoalContribution> contributions(long goalId) { return goals.contributions(Session.userId(), goalId); }

    public long create(String title, String description, BigDecimal target, String currencyCode, LocalDate targetDate) {
        long uid = Session.userId();
        if (currencyCode == null || !currency.exists(currencyCode)) throw new AppException("Выберите валюту цели");
        LocalDate start = DateUtil.today();
        if (targetDate != null && targetDate.isBefore(start)) throw new AppException("Дедлайн не может быть в прошлом");
        return goals.insert(uid, Validators.required(title, "Название", 120), Validators.optional(description, "Описание", 1000),
                Validators.positive(target, "Целевая сумма"), currencyCode, start, targetDate);
    }

    public void update(long id, String title, String description, BigDecimal target, LocalDate targetDate) {
        long uid = Session.userId();
        FinancialGoal g = goals.findById(uid, id).orElseThrow(() -> new AppException("Цель не найдена"));
        if (targetDate != null && targetDate.isBefore(g.start())) throw new AppException("Дедлайн раньше даты создания цели");
        goals.update(uid, id, Validators.required(title, "Название", 120), Validators.optional(description, "Описание", 1000),
                Validators.positive(target, "Целевая сумма"), targetDate);
    }

    /**
     * Пополнение — виртуальное распределение средств: баланс счёта не уменьшается (решение v1, SRS §14).
     * Сумма переводится в валюту цели по курсу на дату пополнения.
     */
    public void contribute(long goalId, long accountId, BigDecimal amount, LocalDate date) {
        final long uid = Session.userId();
        final BigDecimal amt = Validators.positive(amount, "Сумма пополнения");
        final LocalDate d = Parse.date(date, "Дата");
        Db.txRun(() -> {
            FinancialGoal g = goals.findById(uid, goalId).orElseThrow(() -> new AppException("Цель не найдена"));
            if (g.status() != GoalStatus.ACTIVE) throw new AppException("Пополнять можно только активную цель");
            Account acc = accounts.findById(uid, accountId).orElseThrow(() -> new AppException("Счёт не найден"));
            if (!acc.active()) throw new AppException("Счёт деактивирован");
            BigDecimal rate = currency.rate(acc.currency(), g.currency(), d);
            BigDecimal inGoal = amt.multiply(rate).setScale(currency.decimals(g.currency()), RoundingMode.HALF_UP);
            if (inGoal.signum() <= 0) throw new AppException("Сумма слишком мала для конвертации");
            goals.insertContribution(uid, goalId, acc.id(), amt, acc.currency(), inGoal, rate, DateUtil.startOf(d));
            if (goals.saved(uid, goalId).compareTo(g.target()) >= 0) goals.setStatus(uid, goalId, GoalStatus.COMPLETED);
        });
    }

    public void complete(long id) { setStatus(id, GoalStatus.COMPLETED); }

    public void cancel(long id) { setStatus(id, GoalStatus.CANCELLED); }

    public void reopen(long id) { setStatus(id, GoalStatus.ACTIVE); }

    private void setStatus(long id, GoalStatus status) {
        if (goals.setStatus(Session.userId(), id, status) == 0) throw new AppException("Цель не найдена");
    }
}
