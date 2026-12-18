package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.dto.TransactionFilter;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.util.DateUtil;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TransactionRepository {
    /** Данные новой операции (ruleId/occurrence заполняются только для повторяющихся). */
    public record Draft(long userId, long accountId, long categoryId, Long ruleId, LocalDate occurrence, TxType type,
                        BigDecimal amount, String currency, BigDecimal rate, BigDecimal amountBase,
                        String baseCurrency, String description, OffsetDateTime date) { }

    private static final String SELECT = "SELECT t.*, a.name AS account_name, c.name AS category_name "
            + "FROM transactions t JOIN accounts a ON a.id = t.account_id JOIN categories c ON c.id = t.category_id ";

    static Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("account_id"),
                rs.getLong("category_id"), rs.getObject("recurring_rule_id", Long.class),
                rs.getObject("occurrence_date", LocalDate.class), TxType.valueOf(rs.getString("transaction_type")),
                rs.getBigDecimal("amount"), rs.getString("currency_code"), rs.getBigDecimal("fx_rate_to_base"),
                rs.getBigDecimal("amount_base"), rs.getString("base_currency_code"), rs.getString("description"),
                rs.getObject("transaction_date", OffsetDateTime.class),
                rs.getString("account_name"), rs.getString("category_name"));
    }

    private static final String INSERT = "INSERT INTO transactions (user_id, account_id, category_id, recurring_rule_id, "
            + "occurrence_date, transaction_type, amount, currency_code, fx_rate_to_base, amount_base, base_currency_code, "
            + "description, transaction_date) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";

    private static Object[] params(Draft d) {
        return new Object[]{d.userId(), d.accountId(), d.categoryId(), d.ruleId(), d.occurrence(), d.type(),
                d.amount(), d.currency(), d.rate(), d.amountBase(), d.baseCurrency(), d.description(), d.date()};
    }

    public long insert(Draft d) {
        return Db.insertReturningId(INSERT + " RETURNING id", params(d));
    }

    /** Для повторяющихся операций: дубликат (rule, occurrence) молча пропускается → идемпотентность. */
    public Optional<Long> insertIgnoreDuplicate(Draft d) {
        return Db.one(INSERT + " ON CONFLICT (recurring_rule_id, occurrence_date) DO NOTHING RETURNING id",
                rs -> rs.getLong(1), params(d));
    }

    public int update(long userId, long id, Draft d) {
        return Db.update("UPDATE transactions SET account_id=?, category_id=?, transaction_type=?, amount=?, "
                        + "currency_code=?, fx_rate_to_base=?, amount_base=?, base_currency_code=?, description=?, "
                        + "transaction_date=? WHERE id=? AND user_id=?",
                d.accountId(), d.categoryId(), d.type(), d.amount(), d.currency(), d.rate(), d.amountBase(),
                d.baseCurrency(), d.description(), d.date(), id, userId);
    }

    public int delete(long userId, long id) {
        return Db.update("DELETE FROM transactions WHERE id=? AND user_id=?", id, userId);
    }

    public Optional<Transaction> findById(long userId, long id) {
        return Db.one(SELECT + "WHERE t.id=? AND t.user_id=?", TransactionRepository::map, id, userId);
    }

    public List<Transaction> between(long userId, LocalDate from, LocalDate to) {
        return Db.list(SELECT + "WHERE t.user_id=? AND t.transaction_date >= ? AND t.transaction_date < ? "
                        + "ORDER BY t.transaction_date DESC, t.id DESC",
                TransactionRepository::map, userId, DateUtil.startOf(from), DateUtil.startOf(to.plusDays(1)));
    }

    public List<Transaction> recent(long userId, int limit) {
        return Db.list(SELECT + "WHERE t.user_id=? ORDER BY t.transaction_date DESC, t.id DESC LIMIT ?",
                TransactionRepository::map, userId, limit);
    }

    public List<Transaction> search(long userId, TransactionFilter f, int limit) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE t.user_id = ?");
        List<Object> p = new ArrayList<>();
        p.add(userId);
        if (f.text() != null && !f.text().isBlank()) {
            String like = "%" + f.text().trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(COALESCE(t.description,'')) LIKE ? OR LOWER(c.name) LIKE ?)");
            p.add(like);
            p.add(like);
        }
        if (f.from() != null) { sql.append(" AND t.transaction_date >= ?"); p.add(DateUtil.startOf(f.from())); }
        if (f.to() != null) { sql.append(" AND t.transaction_date < ?"); p.add(DateUtil.startOf(f.to().plusDays(1))); }
        if (f.type() != null) { sql.append(" AND t.transaction_type = ?"); p.add(f.type()); }
        if (f.accountId() != null) { sql.append(" AND t.account_id = ?"); p.add(f.accountId()); }
        if (f.categoryId() != null) { sql.append(" AND t.category_id = ?"); p.add(f.categoryId()); }
        TransactionFilter.Sort sort = f.sort() == null ? TransactionFilter.Sort.DATE_DESC : f.sort();
        sql.append(switch (sort) {
            case DATE_DESC -> " ORDER BY t.transaction_date DESC, t.id DESC";
            case DATE_ASC -> " ORDER BY t.transaction_date ASC, t.id ASC";
            case AMOUNT_DESC -> " ORDER BY t.amount_base DESC, t.id DESC";
            case AMOUNT_ASC -> " ORDER BY t.amount_base ASC, t.id ASC";
        });
        sql.append(" LIMIT ?");
        p.add(limit);
        return Db.list(sql.toString(), TransactionRepository::map, p.toArray());
    }
}
