package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.FinancialGoal;
import com.coinkeeper.model.GoalContribution;
import com.coinkeeper.model.GoalStatus;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class GoalRepository {
    static FinancialGoal map(ResultSet rs) throws SQLException {
        return new FinancialGoal(rs.getLong("id"), rs.getLong("user_id"), rs.getString("title"),
                rs.getString("description"), rs.getBigDecimal("target_amount"), rs.getString("currency_code"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("target_date", LocalDate.class),
                GoalStatus.valueOf(rs.getString("status")));
    }

    public long insert(long userId, String title, String description, BigDecimal target, String currency,
                       LocalDate start, LocalDate targetDate) {
        return Db.insertReturningId("INSERT INTO financial_goals (user_id, title, description, target_amount, "
                + "currency_code, start_date, target_date) VALUES (?,?,?,?,?,?,?) RETURNING id",
                userId, title, description, target, currency, start, targetDate);
    }

    public int update(long userId, long id, String title, String description, BigDecimal target, LocalDate targetDate) {
        return Db.update("UPDATE financial_goals SET title=?, description=?, target_amount=?, target_date=? "
                + "WHERE id=? AND user_id=?", title, description, target, targetDate, id, userId);
    }

    public int setStatus(long userId, long id, GoalStatus status) {
        return Db.update("UPDATE financial_goals SET status=? WHERE id=? AND user_id=?", status, id, userId);
    }

    public Optional<FinancialGoal> findById(long userId, long id) {
        return Db.one("SELECT * FROM financial_goals WHERE id=? AND user_id=?", GoalRepository::map, id, userId);
    }

    public List<FinancialGoal> findAll(long userId) {
        return Db.list("SELECT * FROM financial_goals WHERE user_id=? ORDER BY CASE status WHEN 'ACTIVE' THEN 0 ELSE 1 END, "
                + "target_date NULLS LAST, id", GoalRepository::map, userId);
    }

    public void insertContribution(long userId, long goalId, long accountId, BigDecimal amountAccount,
                                   String accountCurrency, BigDecimal amountGoal, BigDecimal rate, OffsetDateTime date) {
        Db.update("INSERT INTO goal_contributions (user_id, goal_id, account_id, amount_account, account_currency_code, "
                + "amount_goal, fx_rate_to_goal, contribution_date) VALUES (?,?,?,?,?,?,?,?)",
                userId, goalId, accountId, amountAccount, accountCurrency, amountGoal, rate, date);
    }

    public BigDecimal saved(long userId, long goalId) {
        return Db.one("SELECT COALESCE(SUM(amount_goal),0) FROM goal_contributions WHERE goal_id=? AND user_id=?",
                rs -> rs.getBigDecimal(1), goalId, userId).orElse(BigDecimal.ZERO);
    }

    public List<GoalContribution> contributions(long userId, long goalId) {
        return Db.list("SELECT gc.*, a.name AS account_name FROM goal_contributions gc JOIN accounts a ON a.id=gc.account_id "
                        + "WHERE gc.goal_id=? AND gc.user_id=? ORDER BY gc.contribution_date DESC, gc.id DESC",
                rs -> new GoalContribution(rs.getLong("id"), rs.getLong("goal_id"), rs.getLong("account_id"),
                        rs.getString("account_name"), rs.getBigDecimal("amount_account"),
                        rs.getString("account_currency_code"), rs.getBigDecimal("amount_goal"),
                        rs.getBigDecimal("fx_rate_to_goal"), rs.getObject("contribution_date", OffsetDateTime.class)),
                goalId, userId);
    }
}
