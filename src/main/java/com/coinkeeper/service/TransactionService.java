package com.coinkeeper.service;

import com.coinkeeper.database.Db;
import com.coinkeeper.dto.TransactionFilter;
import com.coinkeeper.dto.TransactionRequest;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.User;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.repository.CategoryRepository;
import com.coinkeeper.repository.TransactionRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Parse;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class TransactionService {
    private final TransactionRepository transactions = new TransactionRepository();
    private final AccountRepository accounts = new AccountRepository();
    private final CategoryRepository categories = new CategoryRepository();
    private final CurrencyService currency = new CurrencyService();
    private final AccountService accountService = new AccountService();
    private final BudgetService budgetService = new BudgetService();

    public List<Transaction> search(TransactionFilter filter) {
        return transactions.search(Session.userId(), filter == null ? TransactionFilter.all() : filter, 1000);
    }

    /** Создание (id == null) или редактирование. Всё в одной транзакции PostgreSQL. */
    public Transaction save(TransactionRequest r) {
        final long uid = Session.userId();
        final User user = Session.user();
        final BigDecimal amount = Validators.positive(r.amount(), "Сумма");
        final LocalDate date = Parse.date(r.date(), "Дата");
        final String description = Validators.optional(r.description(), "Описание", 255);
        if (r.type() == null) throw new AppException("Выберите тип операции");

        return Db.tx(() -> {
            Account acc = accounts.findById(uid, r.accountId()).orElseThrow(() -> new AppException("Счёт не найден"));
            if (!acc.active()) throw new AppException("Счёт деактивирован");
            Category cat = categories.findById(uid, r.categoryId()).orElseThrow(() -> new AppException("Категория не найдена"));
            if (cat.type() != r.type()) throw new AppException("Тип категории должен совпадать с типом операции");

            BigDecimal rate = currency.rate(acc.currency(), user.baseCurrency(), date);
            BigDecimal base = amount.multiply(rate).setScale(currency.decimals(user.baseCurrency()), RoundingMode.HALF_UP);
            if (base.signum() <= 0) throw new AppException("Сумма слишком мала для конвертации в основную валюту");

            var draft = new TransactionRepository.Draft(uid, acc.id(), cat.id(), null, null, r.type(), amount,
                    acc.currency(), rate, base, user.baseCurrency(), description, DateUtil.startOf(date));

            long id;
            Long oldAccountId = null;
            if (r.id() == null) {
                id = transactions.insert(draft);
            } else {
                Transaction old = transactions.findById(uid, r.id()).orElseThrow(() -> new AppException("Операция не найдена"));
                oldAccountId = old.accountId();
                if (transactions.update(uid, r.id(), draft) == 0) throw new AppException("Операция не найдена");
                id = r.id();
            }
            accountService.ensureNotOverdrawn(acc);
            if (oldAccountId != null && oldAccountId != acc.id()) {
                accounts.findById(uid, oldAccountId).ifPresent(accountService::ensureNotOverdrawn);
            }
            budgetService.recheckAlerts();   // бюджеты и уведомления актуализируются сразу
            return transactions.findById(uid, id).orElseThrow();
        });
    }

    public void delete(long id) {
        final long uid = Session.userId();
        Db.txRun(() -> {
            Transaction t = transactions.findById(uid, id).orElseThrow(() -> new AppException("Операция не найдена"));
            transactions.delete(uid, id);
            accounts.findById(uid, t.accountId()).ifPresent(accountService::ensureNotOverdrawn);
            budgetService.recheckAlerts();
        });
    }
}
