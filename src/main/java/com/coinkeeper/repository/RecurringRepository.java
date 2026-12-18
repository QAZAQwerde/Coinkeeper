package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Frequency;
import com.coinkeeper.model.RecurringRule;
import com.coinkeeper.model.TxType;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class RecurringRepository {
    private static final String SELECT = "SELECT r.*, a.name AS account_name, c.name AS category_name FROM recurring_rules r "
            + "JOIN accounts a ON a.id = r.account_id JOIN categories c ON c.id = r.category_id ";

    static RecurringRule map(ResultSet rs) throws SQLException {
        return new RecurringRule(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("account_id"),
                rs.getLong("category_id"), rs.getString("title"), TxType.valueOf(rs.getString("transaction_type")),
                rs.getBigDecimal("amount"), rs.getString("currency_code"), Frequency.valueOf(rs.getString("frequency")),
                rs.getInt("interval_value"), rs.getObject("start_date", LocalDate.class),
                rs.getObject("end_date", LocalDate.class), rs.getObject("next_run_date", LocalDate.class),
                rs.getObject("last_generated_date", LocalDate.class), rs.getBoolean("is_active"),
                rs.getString("account_name"), rs.getString("category_name"));
    }

    public long insert(long userId, long accountId, long categoryId, String title, TxType type, BigDecimal amount,
                       String currency, Frequency freq, int interval, LocalDate start, LocalDate end) {
        return Db.insertReturningId("INSERT INTO recurring_rules (user_id, account_id, category_id, title, "
                + "transaction_type, amount, currency_code, frequency, interval_value, start_date, end_date, next_run_date) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id",
                userId, accountId, categoryId, title, type, amount, currency, freq, interval, start, end, start);
    }

    public Optional<RecurringRule> findById(long userId, long id) {
        return Db.one(SELECT + "WHERE r.id=? AND r.user_id=?", RecurringRepository::map, id, userId);
    }

    public List<RecurringRule> findAll(long userId) {
        return Db.list(SELECT + "WHERE r.user_id=? ORDER BY r.is_active DESC, r.next_run_date", RecurringRepository::map, userId);
    }

    public List<RecurringRule> findDue(long userId, LocalDate today) {
        return Db.list(SELECT + "WHERE r.user_id=? AND r.is_active AND r.next_run_date <= ? ORDER BY r.next_run_date",
                RecurringRepository::map, userId, today);
    }

    public void advance(long userId, long id, LocalDate nextRun, LocalDate lastGenerated, boolean active) {
        Db.update("UPDATE recurring_rules SET next_run_date=?, last_generated_date=COALESCE(?, last_generated_date), "
                + "is_active=? WHERE id=? AND user_id=?", nextRun, lastGenerated, active, id, userId);
    }

    public int setActive(long userId, long id, boolean active) {
        return Db.update("UPDATE recurring_rules SET is_active=? WHERE id=? AND user_id=?", active, id, userId);
    }
}
