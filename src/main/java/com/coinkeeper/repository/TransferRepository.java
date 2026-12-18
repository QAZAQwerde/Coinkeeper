package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Transfer;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class TransferRepository {
    private static final String SELECT = "SELECT tr.*, fa.name AS from_name, ta.name AS to_name FROM transfers tr "
            + "JOIN accounts fa ON fa.id = tr.from_account_id JOIN accounts ta ON ta.id = tr.to_account_id ";

    private static Transfer map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Transfer(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("from_account_id"),
                rs.getLong("to_account_id"), rs.getBigDecimal("from_amount"), rs.getBigDecimal("to_amount"),
                rs.getString("from_currency_code"), rs.getString("to_currency_code"), rs.getBigDecimal("exchange_rate"),
                rs.getObject("transaction_date", OffsetDateTime.class), rs.getString("description"),
                rs.getString("from_name"), rs.getString("to_name"));
    }

    public long insert(long userId, long fromId, long toId, BigDecimal fromAmount, BigDecimal toAmount,
                       String fromCur, String toCur, BigDecimal rate, OffsetDateTime date, String description) {
        return Db.insertReturningId("INSERT INTO transfers (user_id, from_account_id, to_account_id, from_amount, "
                + "to_amount, from_currency_code, to_currency_code, exchange_rate, transaction_date, description) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?) RETURNING id",
                userId, fromId, toId, fromAmount, toAmount, fromCur, toCur, rate, date, description);
    }

    public Optional<Transfer> findById(long userId, long id) {
        return Db.one(SELECT + "WHERE tr.id=? AND tr.user_id=?", TransferRepository::map, id, userId);
    }

    public int delete(long userId, long id) {
        return Db.update("DELETE FROM transfers WHERE id=? AND user_id=?", id, userId);
    }

    public List<Transfer> recent(long userId, int limit) {
        return Db.list(SELECT + "WHERE tr.user_id=? ORDER BY tr.transaction_date DESC, tr.id DESC LIMIT ?",
                TransferRepository::map, userId, limit);
    }
}
