package com.coinkeeper.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Создаёт таблицы из schema.sql при первом запуске (скрипт идемпотентен). */
public final class DatabaseInitializer {
    private DatabaseInitializer() {}

    public static void ensureSchema() throws SQLException, IOException {
        String script;
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/database/schema.sql")) {
            if (in == null) throw new IOException("schema.sql не найден в ресурсах");
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Connection c = Db.open()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                for (String sql : split(script)) st.execute(sql);
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
            c.commit();
        }
    }

    /** Выражение заканчивается на ';' в конце строки; строки-комментарии пропускаются. */
    static List<String> split(String script) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String line : script.split("\\R")) {
            String t = line.strip();
            if (t.startsWith("--")) continue;
            cur.append(line).append('\n');
            if (t.endsWith(";")) {
                String s = cur.toString().strip();
                out.add(s.substring(0, s.length() - 1));
                cur.setLength(0);
            }
        }
        return out;
    }
}
