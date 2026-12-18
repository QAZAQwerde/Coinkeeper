package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.ExchangeRate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ExchangeRateRepository {
    public void upsert(String base, String quote, BigDecimal rate, LocalDate date, String source) {
        Db.update("INSERT INTO exchange_rates (base_currency, quote_currency, rate, rate_date, source) VALUES (?,?,?,?,?) "
                + "ON CONFLICT (base_currency, quote_currency, rate_date) DO UPDATE SET rate=EXCLUDED.rate, source=EXCLUDED.source",
                base, quote, rate, date, source);
    }

    public Optional<BigDecimal> latestOnOrBefore(String base, String quote, LocalDate date) {
        return Db.one("SELECT rate FROM exchange_rates WHERE base_currency=? AND quote_currency=? AND rate_date<=? "
                + "ORDER BY rate_date DESC LIMIT 1", rs -> rs.getBigDecimal(1), base, quote, date);
    }

    public List<ExchangeRate> recent(int limit) {
        return Db.list("SELECT * FROM exchange_rates ORDER BY rate_date DESC, base_currency, quote_currency LIMIT ?",
                rs -> new ExchangeRate(rs.getLong("id"), rs.getString("base_currency"), rs.getString("quote_currency"),
                        rs.getBigDecimal("rate"), rs.getObject("rate_date", LocalDate.class), rs.getString("source")),
                limit);
    }
}
