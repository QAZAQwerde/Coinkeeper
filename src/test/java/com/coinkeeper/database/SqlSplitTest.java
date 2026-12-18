package com.coinkeeper.database;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SqlSplitTest {
    @Test void schemaSplitsIntoStatementsWithoutTrailingSemicolons() throws IOException {
        String script;
        try (var in = getClass().getResourceAsStream("/database/schema.sql")) {
            assertNotNull(in);
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        var statements = DatabaseInitializer.split(script);
        assertTrue(statements.size() > 20);
        assertTrue(statements.stream().noneMatch(s -> s.endsWith(";")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS transactions")));
    }
}
