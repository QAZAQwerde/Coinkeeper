package com.coinkeeper.service;

import com.coinkeeper.database.Db;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Frequency;
import com.coinkeeper.model.RecurringRule;
import com.coinkeeper.model.TxType;
import com.coinkeeper.model.User;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.repository.CategoryRepository;
import com.coinkeeper.repository.RecurringRepository;
import com.coinkeeper.repository.TransactionRepository;
import com.coinkeeper.scheduler.Recurrence;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Parse;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RecurringService {
    public record Result(int generated, List<String> errors) { }

    private final RecurringRepository rules = new RecurringRepository();
    private final TransactionRepository transactions = new TransactionRepository();
    private final AccountRepository accounts = new AccountRepository();
    private final CategoryRepository categories = new CategoryRepository();
    private final CurrencyService currency = new CurrencyService();
    private final BudgetService budgetService = new BudgetService();

    public List<RecurringRule> list() { return rules.findAll(Session.userId()); }

    public long create(String title, TxType type, BigDecimal amount, long accountId, long categoryId, Frequency freq,
                       int interval, LocalDate start, LocalDate end) {
        final long uid = Session.userId();
        final String t = Validators.required(title, "Название", 150);
        final BigDecimal amt = Validators.positive(amount, "Сумма");
        final LocalDate s = Parse.date(start, "Начало");
        if (type == null || freq == null) throw new AppException("Заполните тип и частоту");
        if (interval < 1) throw new AppException("Интервал должен быть не меньше 1");
        if (end != null && end.isBefore(s)) throw new AppException("Окончание раньше начала");
        Account acc = accounts.findById(uid, accountId).orElseThrow(() -> new AppException("Счёт не найден"));
        Category cat = categories.findById(uid, categoryId).orElseThrow(() -> new AppException("Категория не найдена"));
        if (cat.type() != type) throw new AppException("Тип категории должен совпадать с типом операции");
        return rules.insert(uid, acc.id(), cat.id(), t, type, amt, acc.currency(), freq, interval, s, end);
    }

    public void setActive(long id, boolean active) {
        if (rules.setActive(Session.userId(), id, active) == 0) throw new AppException("Правило не найдено");
    }

    /**
     * Проверка пропущенных запусков (вызывается при входе и по таймеру). Идемпотентна:
     * уникальный ключ (rule, дата повторения) в БД не даёт создать дубликат операции.
     */
    public Result processDue() {
        final User user = Session.user();
        final LocalDate today = DateUtil.today();
        int generated = 0;
        List<String> errors = new ArrayList<>();
        for (RecurringRule r : rules.findDue(user.id(), today)) {
            try {
                generated += Db.tx(() -> generateFor(user, r, today));
            } catch (AppException e) {
                errors.add("«" + r.title() + "»: " + e.getMessage());
            }
        }
        if (generated > 0) budgetService.recheckAlerts();
        return new Result(generated, errors);
    }

    private int generateFor(User user, RecurringRule r, LocalDate today) {
        Account acc = accounts.findById(user.id(), r.accountId()).orElseThrow(() -> new AppException("Счёт не найден"));
        if (!acc.active()) throw new AppException("Счёт деактивирован");
        int created = 0;
        LocalDate run = r.nextRun();
        LocalDate lastRun = null;
        while (!run.isAfter(today) && (r.end() == null || !run.isAfter(r.end()))) {
            BigDecimal rate = currency.rate(r.currency(), user.baseCurrency(), run);
            BigDecimal base = r.amount().multiply(rate).setScale(currency.decimals(user.baseCurrency()), RoundingMode.HALF_UP);
            if (base.signum() <= 0) throw new AppException("Сумма слишком мала для конвертации");
            var draft = new TransactionRepository.Draft(user.id(), r.accountId(), r.categoryId(), r.id(), run, r.type(),
                    r.amount(), r.currency(), rate, base, user.baseCurrency(), r.title(), DateUtil.startOf(run));
            if (transactions.insertIgnoreDuplicate(draft).isPresent()) created++;
            lastRun = run;
            run = Recurrence.nextAfter(r.start(), r.frequency(), r.interval(), run);
        }
        boolean stillActive = r.end() == null || !run.isAfter(r.end());
        rules.advance(user.id(), r.id(), run, lastRun, stillActive);
        return created;
    }
}
