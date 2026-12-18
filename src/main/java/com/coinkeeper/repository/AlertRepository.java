package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Alert;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public class AlertRepository {
    private static Alert map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Alert(rs.getLong("id"), rs.getLong("user_id"), rs.getObject("budget_id", Long.class),
                rs.getString("alert_type"), rs.getBigDecimal("threshold_percent"), rs.getString("message"),
                rs.getBoolean("is_read"), rs.getObject("created_at", OffsetDateTime.class));
    }

    /** Повторное уведомление для того же ключа (бюджет + период + порог) не создаётся. */
    public void insertIfAbsent(long userId, long budgetId, String type, BigDecimal threshold, String message, String dedupKey) {
        Db.update("INSERT INTO alerts (user_id, budget_id, alert_type, threshold_percent, message, dedup_key) "
                + "VALUES (?,?,?,?,?,?) ON CONFLICT (user_id, dedup_key) DO NOTHING",
                userId, budgetId, type, threshold, message, dedupKey);
    }

    /** Актуализация: убираем уведомления о порогах выше текущего процента использования. */
    public void deleteAbove(long userId, long budgetId, BigDecimal percent) {
        Db.update("DELETE FROM alerts WHERE user_id=? AND budget_id=? AND threshold_percent > ?", userId, budgetId, percent);
    }

    public List<Alert> list(long userId, boolean unreadOnly, int limit) {
        return Db.list("SELECT * FROM alerts WHERE user_id=?" + (unreadOnly ? " AND NOT is_read" : "")
                + " ORDER BY created_at DESC, id DESC LIMIT ?", AlertRepository::map, userId, limit);
    }

    public int countUnread(long userId) {
        return Db.one("SELECT COUNT(*) FROM alerts WHERE user_id=? AND NOT is_read", rs -> rs.getInt(1), userId).orElse(0);
    }

    public void markRead(long userId, long id) {
        Db.update("UPDATE alerts SET is_read=TRUE WHERE id=? AND user_id=?", id, userId);
    }

    public void markAllRead(long userId) {
        Db.update("UPDATE alerts SET is_read=TRUE WHERE user_id=? AND NOT is_read", userId);
    }
}
