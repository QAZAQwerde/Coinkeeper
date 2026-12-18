package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UserRepository {
    private static final String COLS = "id, full_name, email, password_hash, base_currency_code, alert_thresholds, date_format";

    static User map(ResultSet rs) throws SQLException {
        return new User(rs.getLong("id"), rs.getString("full_name"), rs.getString("email"),
                rs.getString("password_hash"), rs.getString("base_currency_code"),
                rs.getString("alert_thresholds"), rs.getString("date_format"));
    }

    public long insert(String fullName, String email, String hash, String baseCurrency) {
        return Db.insertReturningId(
                "INSERT INTO users (full_name, email, password_hash, base_currency_code) VALUES (?,?,?,?) RETURNING id",
                fullName, email, hash, baseCurrency);
    }

    public Optional<User> findByEmail(String email) {
        return Db.one("SELECT " + COLS + " FROM users WHERE email = ?", UserRepository::map, email);
    }

    public Optional<User> findById(long id) {
        return Db.one("SELECT " + COLS + " FROM users WHERE id = ?", UserRepository::map, id);
    }

    public void updateProfile(long id, String fullName, String baseCurrency, String thresholds, String dateFormat) {
        Db.update("UPDATE users SET full_name=?, base_currency_code=?, alert_thresholds=?, date_format=?, "
                + "updated_at=CURRENT_TIMESTAMP WHERE id=?", fullName, baseCurrency, thresholds, dateFormat, id);
    }
}
