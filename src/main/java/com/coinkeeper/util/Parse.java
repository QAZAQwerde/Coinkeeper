package com.coinkeeper.util;

import com.coinkeeper.exception.AppException;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class Parse {
    private Parse() {}

    public static BigDecimal decimal(String s, String field) {
        if (s == null || s.isBlank()) throw new AppException("Поле «" + field + "» обязательно");
        try {
            return new BigDecimal(s.replaceAll("[\s\u00A0]", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new AppException("Поле «" + field + "»: введите число");
        }
    }

    public static BigDecimal decimalOrNull(String s, String field) {
        return (s == null || s.isBlank()) ? null : decimal(s, field);
    }

    public static LocalDate date(LocalDate d, String field) {
        if (d == null) throw new AppException("Поле «" + field + "» обязательно");
        return d;
    }
}
