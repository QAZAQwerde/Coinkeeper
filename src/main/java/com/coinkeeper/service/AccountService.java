package com.coinkeeper.service;

import com.coinkeeper.config.AppConfig;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.AccountBalance;
import com.coinkeeper.model.AccountType;
import com.coinkeeper.repository.AccountRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.util.List;

public class AccountService {
    private final AccountRepository accounts = new AccountRepository();
    private final CurrencyService currency = new CurrencyService();

    public List<AccountBalance> listWithBalances() { return accounts.findAllWithBalance(Session.userId()); }

    public List<Account> listActive() { return accounts.findAll(Session.userId(), true); }

    public long create(String name, AccountType type, String currencyCode, BigDecimal initial) {
        long uid = Session.userId();
        String n = Validators.required(name, "Название", 100);
        if (type == null) throw new AppException("Выберите тип счёта");
        if (currencyCode == null || !currency.exists(currencyCode)) throw new AppException("Выберите валюту счёта");
        BigDecimal init = checkInitial(initial);
        return accounts.insert(uid, n, type, currencyCode, init);
    }

    /** Валюта счёта не меняется: к ней привязаны операции (составной внешний ключ). */
    public void update(long id, String name, AccountType type, BigDecimal initial) {
        long uid = Session.userId();
        String n = Validators.required(name, "Название", 100);
        BigDecimal init = checkInitial(initial);
        com.coinkeeper.database.Db.txRun(() -> {
            if (accounts.update(uid, id, n, type, init) == 0) throw new AppException("Счёт не найден");
            ensureNotOverdrawn(accounts.findById(uid, id).orElseThrow());
        });
    }

    public void setActive(long id, boolean active) {
        if (accounts.setActive(Session.userId(), id, active) == 0) throw new AppException("Счёт не найден");
    }

    public BigDecimal balance(long id) { return accounts.balance(Session.userId(), id); }

    /** Правило отрицательного баланса (решение по SRS §14): по умолчанию овердрафт запрещён. */
    public void ensureNotOverdrawn(Account acc) {
        if (AppConfig.allowOverdraft()) return;
        if (accounts.balance(Session.userId(), acc.id()).signum() < 0) {
            throw new AppException("Недостаточно средств на счёте «" + acc.name() + "»");
        }
    }

    private BigDecimal checkInitial(BigDecimal initial) {
        BigDecimal v = initial == null ? BigDecimal.ZERO : initial;
        if (v.scale() > 4) throw new AppException("Начальный баланс: не более 4 знаков после запятой");
        if (v.signum() < 0 && !AppConfig.allowOverdraft()) throw new AppException("Начальный баланс не может быть отрицательным");
        return v;
    }
}
