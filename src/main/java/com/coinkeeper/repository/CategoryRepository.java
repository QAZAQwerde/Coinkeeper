package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.TxType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CategoryRepository {
    static Category map(ResultSet rs) throws SQLException {
        return new Category(rs.getLong("id"), rs.getLong("user_id"), rs.getString("name"),
                TxType.valueOf(rs.getString("category_type")), rs.getString("color"), rs.getString("icon"),
                rs.getBoolean("is_default"));
    }

    public long insert(long userId, String name, TxType type, String color, String icon, boolean isDefault) {
        return Db.insertReturningId("INSERT INTO categories (user_id, name, category_type, color, icon, is_default) "
                + "VALUES (?,?,?,?,?,?) RETURNING id", userId, name, type, color, icon, isDefault);
    }

    /** Тип категории не меняется: от него зависят существующие операции. */
    public int update(long userId, long id, String name, String color, String icon) {
        return Db.update("UPDATE categories SET name=?, color=?, icon=? WHERE id=? AND user_id=?",
                name, color, icon, id, userId);
    }

    public int delete(long userId, long id) {
        return Db.update("DELETE FROM categories WHERE id=? AND user_id=?", id, userId);
    }

    public boolean isUsed(long userId, long id) {
        return Db.one("SELECT (SELECT COUNT(*) FROM transactions WHERE category_id=? AND user_id=?)"
                        + " + (SELECT COUNT(*) FROM recurring_rules WHERE category_id=? AND user_id=?)"
                        + " + (SELECT COUNT(*) FROM budget_category_limits WHERE category_id=? AND user_id=?)",
                rs -> rs.getLong(1), id, userId, id, userId, id, userId).orElse(0L) > 0;
    }

    public Optional<Category> findById(long userId, long id) {
        return Db.one("SELECT * FROM categories WHERE id=? AND user_id=?", CategoryRepository::map, id, userId);
    }

    public List<Category> findAll(long userId, TxType typeOrNull) {
        if (typeOrNull == null) {
            return Db.list("SELECT * FROM categories WHERE user_id=? ORDER BY category_type, name",
                    CategoryRepository::map, userId);
        }
        return Db.list("SELECT * FROM categories WHERE user_id=? AND category_type=? ORDER BY name",
                CategoryRepository::map, userId, typeOrNull);
    }
}
