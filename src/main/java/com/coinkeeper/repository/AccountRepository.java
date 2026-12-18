package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.AccountBalance;
import com.coinkeeper.model.AccountType;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class AccountRepository {
    /** Balance = initial + income − expense + transfers in − transfers out (в валюте счёта). */
    private static final String BALANCE_EXPR =
            "a.initial_balance"
            + " + COALESCE((SELECT SUM(CASE WHEN t.transaction_type='INCOME' THEN t.amount ELSE -t.amount END)"
            + "             FROM transactions t WHERE t.account_id = a.id), 0)"
            + " + COALESCE((SELECT SUM(tr.to_amount) FROM transfers tr WHERE tr.to_account_id = a.id), 0)"
            + " - COALESCE((SELECT SUM(tr.from_amount) FROM transfers tr WHERE tr.from_account_id = a.id), 0)";

    static Account map(ResultSet rs) throws SQLException {
        return new Account(rs.getLong("id"), rs.getLong("user_id"), rs.getString("name"),
                AccountType.valueOf(rs.getString("account_type")), rs.getString("currency_code"),
                rs.getBigDecimal("initial_balance"), rs.getBoolean("is_active"));
    }

    public long insert(long userId, String name, AccountType type, String currency, BigDecimal initial) {
        return Db.insertReturningId("INSERT INTO accounts (user_id, name, account_type, currency_code, initial_balance) "
                + "VALUES (?,?,?,?,?) RETURNING id", userId, name, type, currency, initial);
    }

    public int update(long userId, long id, String name, AccountType type, BigDecimal initial) {
        return Db.update("UPDATE accounts SET name=?, account_type=?, initial_balance=? WHERE id=? AND user_id=?",
                name, type, initial, id, userId);
    }

    public int setActive(long userId, long id, boolean active) {
        return Db.update("UPDATE accounts SET is_active=? WHERE id=? AND user_id=?", active, id, userId);
    }

    public Optional<Account> findById(long userId, long id) {
        return Db.one("SELECT * FROM accounts a WHERE id=? AND user_id=?", AccountRepository::map, id, userId);
    }

    public List<Account> findAll(long userId, boolean onlyActive) {
        return Db.list("SELECT * FROM accounts WHERE user_id=?" + (onlyActive ? " AND is_active" : "")
                + " ORDER BY is_active DESC, name", AccountRepository::map, userId);
    }

    public List<AccountBalance> findAllWithBalance(long userId) {
        return Db.list("SELECT a.*, (" + BALANCE_EXPR + ") AS balance FROM accounts a WHERE a.user_id=? "
                        + "ORDER BY a.is_active DESC, a.name",
                rs -> new AccountBalance(map(rs), rs.getBigDecimal("balance")), userId);
    }

    public BigDecimal balance(long userId, long accountId) {
        return Db.one("SELECT (" + BALANCE_EXPR + ") FROM accounts a WHERE a.id=? AND a.user_id=?",
                rs -> rs.getBigDecimal(1), accountId, userId).orElse(BigDecimal.ZERO);
    }
}
