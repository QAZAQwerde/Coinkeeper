package com.coinkeeper.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Настройки из переменных окружения; при отсутствии — из файла .env в рабочей папке. */
public final class AppConfig {
    private static final Map<String, String> DOTENV = loadDotEnv();

    private AppConfig() {}

    public static String dbUrl() { return get("COINKEEPER_DB_URL", "jdbc:postgresql://localhost:5432/coinkeeper"); }
    public static String dbUser() { return get("COINKEEPER_DB_USER", "postgres"); }
    public static String dbPassword() { return get("COINKEEPER_DB_PASSWORD", ""); }
    public static boolean allowOverdraft() { return Boolean.parseBoolean(get("COINKEEPER_ALLOW_OVERDRAFT", "false")); }

    private static String get(String key, String def) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) v = DOTENV.get(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }

    private static Map<String, String> loadDotEnv() {
        Map<String, String> map = new HashMap<>();
        Path p = Path.of(".env");
        if (!Files.isRegularFile(p)) return map;
        try {
            for (String line : Files.readAllLines(p)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                int i = line.indexOf('=');
                map.put(line.substring(0, i).trim(), line.substring(i + 1).trim());
            }
        } catch (IOException ignored) { }
        return map;
    }
}
