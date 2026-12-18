package com.coinkeeper.service;

import com.coinkeeper.database.Db;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Transfer;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.repository.TransferRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Parse;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Переводы между своими счетами (в том числе в разных валютах). Не являются доходом/расходом. */
public class TransferService {
    private final TransferRepository transfers = new TransferRepository();
    private final AccountRepository accounts = new AccountRepository();
    private final CurrencyService currency = new CurrencyService();
    private final AccountService accountService = new AccountService();

    public List<Transfer> recent() { return transfers.recent(Session.userId(), 50); }

    public long transfer(long fromId, long toId, BigDecimal amount, LocalDate date, String description) {
        final long uid = Session.userId();
        final BigDecimal amt = Validators.positive(amount, "Сумма");
        final LocalDate d = Parse.date(date, "Дата");
        final String desc = Validators.optional(description, "Описание", 255);
        if (fromId == toId) throw new AppException("Выберите два разных счёта");
        return Db.tx(() -> {
            Account from = accounts.findById(uid, fromId).orElseThrow(() -> new AppException("Счёт-источник не найден"));
            Account to = accounts.findById(uid, toId).orElseThrow(() -> new AppException("Счёт-получатель не найден"));
            if (!from.active() || !to.active()) throw new AppException("Оба счёта должны быть активны");
            BigDecimal rate = currency.rate(from.currency(), to.currency(), d);
            BigDecimal toAmount = amt.multiply(rate).setScale(currency.decimals(to.currency()), RoundingMode.HALF_UP);
            if (toAmount.signum() <= 0) throw new AppException("Сумма слишком мала для конвертации");
            long id = transfers.insert(uid, from.id(), to.id(), amt, toAmount, from.currency(), to.currency(),
                    rate, DateUtil.startOf(d), desc);
            accountService.ensureNotOverdrawn(from);
            return id;
        });
    }

    public void delete(long id) {
        final long uid = Session.userId();
        Db.txRun(() -> {
            Transfer t = transfers.findById(uid, id).orElseThrow(() -> new AppException("Перевод не найден"));
            transfers.delete(uid, id);
            accounts.findById(uid, t.toAccountId()).ifPresent(accountService::ensureNotOverdrawn);
        });
    }
}
