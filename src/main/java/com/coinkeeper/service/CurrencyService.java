package com.coinkeeper.service;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Currency;
import com.coinkeeper.repository.CurrencyRepository;
import com.coinkeeper.repository.ExchangeRateRepository;
import com.coinkeeper.model.ExchangeRate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CurrencyService {
    private static volatile Map<String, Currency> cache;
    private final ExchangeRateRepository rates = new ExchangeRateRepository();
    private final CurrencyRepository currencies = new CurrencyRepository();

    private Map<String, Currency> cache() {
        Map<String, Currency> c = cache;
        if (c == null) {
            c = new LinkedHashMap<>();
            for (Currency cur : currencies.findAll()) c.put(cur.code(), cur);
            cache = c;
        }
        return c;
    }

    public List<Currency> all() { return new ArrayList<>(cache().values()); }

    public boolean exists(String code) { return cache().containsKey(code); }

    public int decimals(String code) {
        Currency c = cache().get(code);
        return c == null ? 2 : c.decimals();
    }

    /** Курс «1 from = X to» на дату; бросает AppException, если курса нет. */
    public BigDecimal rate(String from, String to, LocalDate date) {
        return new RateResolver(rates::latestOnOrBefore).resolve(from, to, date);
    }

    /** Конвертация с округлением HALF_UP до знаков валюты-получателя (один раз, в конце). */
    public BigDecimal convert(BigDecimal amount, String from, String to, LocalDate date) {
        return amount.multiply(rate(from, to, date)).setScale(decimals(to), RoundingMode.HALF_UP);
    }

    public void setRate(String base, String quote, BigDecimal rate, LocalDate date) {
        if (base == null || quote == null || base.equals(quote)) throw new AppException("Выберите две разные валюты");
        if (rate == null || rate.signum() <= 0) throw new AppException("Курс должен быть больше нуля");
        if (rate.scale() > 8) throw new AppException("Курс: не более 8 знаков после запятой");
        if (date == null) throw new AppException("Укажите дату курса");
        rates.upsert(base, quote, rate, date, "manual");
    }

    public List<ExchangeRate> recentRates() { return rates.recent(100); }
}
