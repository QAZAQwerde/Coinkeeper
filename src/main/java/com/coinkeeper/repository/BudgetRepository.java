package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Budget;
import com.coinkeeper.model.BudgetLimit;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class BudgetRepository {
    static Budget map(ResultSet rs) throws SQLException {
        return new Budget(rs.getLong("id"), rs.getLong("user_id"), rs.getString("name"), rs.getBigDecimal("amount"),
                rs.getString("currency_code"), rs.getObject("period_start", LocalDate.class),
                rs.getObject("period_end", LocalDate.class));
    }

    public long insert(long userId, String name, BigDecimal amount, String currency, LocalDate start, LocalDate end) {
        return Db.insertReturningId("INSERT INTO budgets (user_id, name, amount, currency_code, period_start, period_end) "
                + "VALUES (?,?,?,?,?,?) RETURNING id", userId, name, amount, currency, start, end);
    }

    public int update(long userId, long id, String name, BigDecimal amount, String currency, LocalDate start, LocalDate end) {
        return Db.update("UPDATE budgets SET name=?, amount=?, currency_code=?, period_start=?, period_end=? "
                + "WHERE id=? AND user_id=?", name, amount, currency, start, end, id, userId);
    }

    public int delete(long userId, long id) {
        return Db.update("DELETE FROM budgets WHERE id=? AND user_id=?", id, userId);
    }

    public Optional<Budget> findById(long userId, long id) {
        return Db.one("SELECT * FROM budgets WHERE id=? AND user_id=?", BudgetRepository::map, id, userId);
    }

    public List<Budget> findAll(long userId) {
        return Db.list("SELECT * FROM budgets WHERE user_id=? ORDER BY period_end DESC, name", BudgetRepository::map, userId);
    }

    public List<Budget> overlapping(long userId, LocalDate from, LocalDate to) {
        return Db.list("SELECT * FROM budgets WHERE user_id=? AND period_start <= ? AND period_end >= ? ORDER BY name",
                BudgetRepository::map, userId, to, from);
    }

    public void insertLimit(long userId, long budgetId, long categoryId, BigDecimal amount) {
        Db.update("INSERT INTO budget_category_limits (user_id, budget_id, category_id, amount) VALUES (?,?,?,?)",
                userId, budgetId, categoryId, amount);
    }

    public void deleteLimits(long userId, long budgetId) {
        Db.update("DELETE FROM budget_category_limits WHERE budget_id=? AND user_id=?", budgetId, userId);
    }

    public List<BudgetLimit> limits(long userId, long budgetId) {
        return Db.list("SELECT l.id, l.budget_id, l.category_id, c.name, l.amount FROM budget_category_limits l "
                        + "JOIN categories c ON c.id = l.category_id WHERE l.budget_id=? AND l.user_id=? ORDER BY c.name",
                rs -> new BudgetLimit(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4), rs.getBigDecimal(5)),
                budgetId, userId);
    }
}
