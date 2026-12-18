package com.coinkeeper.service;

import com.coinkeeper.exception.AppException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RateResolverTest {
    private static final LocalDate D = LocalDate.of(2026, 12, 1);

    private RateResolver with(Map<String, String> rates) {
        Map<String, BigDecimal> m = new HashMap<>();
        rates.forEach((k, v) -> m.put(k, new BigDecimal(v)));
        return new RateResolver((b, q, d) -> Optional.ofNullable(m.get(b + ">" + q)));
    }

    @Test void sameCurrencyIsOne() {
        assertEquals(BigDecimal.ONE, with(Map.of()).resolve("KZT", "KZT", D));
    }

    @Test void directRate() {
        assertEquals(new BigDecimal("480"), with(Map.of("USD>KZT", "480")).resolve("USD", "KZT", D));
    }

    @Test void inverseRate() {
        assertEquals(new BigDecimal("0.00208333"), with(Map.of("USD>KZT", "480")).resolve("KZT", "USD", D));
    }

    @Test void crossRateViaUsd() {
        var r = with(Map.of("USD>KZT", "480", "USD>EUR", "0.92")).resolve("EUR", "KZT", D);
        // EUR→USD = 1/0.92 = 1.08695652; ×480 = 521.73913...
        assertTrue(r.subtract(new BigDecimal("521.7391")).abs().compareTo(new BigDecimal("0.001")) < 0, "получили " + r);
    }

    @Test void missingRateThrowsInsteadOfUsingOne() {
        assertThrows(AppException.class, () -> with(Map.of()).resolve("EUR", "KZT", D));
        assertThrows(AppException.class, () -> with(Map.of("USD>KZT", "480")).resolve("EUR", "KZT", D));
    }
}
