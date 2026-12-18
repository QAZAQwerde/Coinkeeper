package com.coinkeeper.database;

import com.coinkeeper.config.AppConfig;
import com.coinkeeper.exception.AppException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Тонкая обёртка над JDBC. Все запросы — PreparedStatement + try-with-resources.
 * Db.tx(...) открывает транзакцию PostgreSQL (commit/rollback); вложенные вызовы
 * репозиториев внутри неё используют то же соединение.
 */
public final class Db {
    @FunctionalInterface
    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    @FunctionalInterface
    private interface SqlFn<T> { T apply(Connection c) throws SQLException; }

    private static final ThreadLocal<Connection> CURRENT = new ThreadLocal<>();

    private Db() {}

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword());
    }

    public static <T> List<T> list(String sql, RowMapper<T> mapper, Object... params) {
        return run(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    List<T> out = new ArrayList<>();
                    while (rs.next()) out.add(mapper.map(rs));
                    return out;
                }
            }
        });
    }

    public static <T> Optional<T> one(String sql, RowMapper<T> mapper, Object... params) {
        List<T> l = list(sql, mapper, params);
        return l.isEmpty() ? Optional.empty() : Optional.ofNullable(l.get(0));
    }

    public static int update(String sql, Object... params) {
        return run(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, params);
                return ps.executeUpdate();
            }
        });
    }

    /** INSERT ... RETURNING id. */
    public static long insertReturningId(String sql, Object... params) {
        return one(sql, rs -> rs.getLong(1), params)
                .orElseThrow(() -> new AppException("Не удалось сохранить запись"));
    }

    public static <T> T tx(Supplier<T> work) {
        if (CURRENT.get() != null) return work.get();
        try (Connection c = open()) {
            c.setAutoCommit(false);
            CURRENT.set(c);
            try {
                T result = work.get();
                c.commit();
                return result;
            } catch (RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                CURRENT.remove();
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static void txRun(Runnable work) {
        tx(() -> { work.run(); return null; });
    }

    private static <T> T run(SqlFn<T> fn) {
        Connection cur = CURRENT.get();
        try {
            if (cur != null) return fn.apply(cur);
            try (Connection c = open()) {
                return fn.apply(c);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof Enum<?> e) p = e.name();
            ps.setObject(i + 1, p);
        }
    }

    private static AppException translate(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        return switch (state) {
            case "23505" -> new AppException("Такая запись уже существует", e);
            case "23503" -> new AppException("Операция нарушает связи данных (запись используется или не принадлежит вам)", e);
            case "23514" -> new AppException("Значение не проходит проверку ограничений базы данных", e);
            default -> state.startsWith("08")
                    ? new AppException("Нет соединения с PostgreSQL. Проверьте настройки подключения (.env).", e)
                    : new AppException("Ошибка базы данных: " + e.getMessage(), e);
        };
    }
}
