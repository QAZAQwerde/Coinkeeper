package com.coinkeeper.service;

import com.coinkeeper.exception.AppException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Чистая логика подбора курса (без БД — легко тестируется).
 * Курс «1 base = rate quote». Порядок: прямой → обратный → через USD (нужны оба плеча).
 * Если курса нет — понятная ошибка, курс 1 НИКОГДА не подставляется (FR-06).
 */
public final class RateResolver {
    public interface Source {
        /** Последний курс base→quote на дату или раньше. */
        Optional<BigDecimal> latest(String base, String quote, LocalDate date);
    }

    public static final String PIVOT = "USD";
    private final Source source;

    public RateResolver(Source source) { this.source = source; }

    public BigDecimal resolve(String from, String to, LocalDate date) {
        if (from.equals(to)) return BigDecimal.ONE;
        Optional<BigDecimal> direct = directOrInverse(from, to, date);
        if (direct.isPresent()) return direct.get();
        if (!from.equals(PIVOT) && !to.equals(PIVOT)) {
            Optional<BigDecimal> a = directOrInverse(from, PIVOT, date);
            Optional<BigDecimal> b = directOrInverse(PIVOT, to, date);
            if (a.isPresent() && b.isPresent()) {
                return a.get().multiply(b.get()).setScale(8, RoundingMode.HALF_UP);
            }
        }
        throw new AppException("Нет курса " + from + " → " + to + " на " + date
                + ". Добавьте курс: Настройки → Курсы валют.");
    }

    private Optional<BigDecimal> directOrInverse(String from, String to, LocalDate date) {
        Optional<BigDecimal> d = source.latest(from, to, date);
        if (d.isPresent()) return d;
        return source.latest(to, from, date)
                .map(inv -> BigDecimal.ONE.divide(inv, 8, RoundingMode.HALF_UP));
    }
}
