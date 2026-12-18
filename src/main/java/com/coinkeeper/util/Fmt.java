package com.coinkeeper.util;

import com.coinkeeper.security.Session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Fmt {
    private static final Locale RU = Locale.forLanguageTag("ru-RU");

    private Fmt() {}

    public static String money(BigDecimal v, String currency) {
        NumberFormat nf = NumberFormat.getNumberInstance(RU);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(v) + " " + currency;
    }

    public static String number(BigDecimal v) {
        NumberFormat nf = NumberFormat.getNumberInstance(RU);
        nf.setMaximumFractionDigits(8);
        return nf.format(v);
    }

    public static String percent(BigDecimal v) {
        return v.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    public static String date(LocalDate d) {
        if (d == null) return "—";
        String pattern = Session.isLoggedIn() ? Session.user().dateFormat() : "dd.MM.yyyy";
        return d.format(DateTimeFormatter.ofPattern(pattern));
    }

    public static String date(OffsetDateTime t) { return t == null ? "—" : date(DateUtil.toLocal(t)); }

    public static String month(YearMonth m) {
        return m.format(DateTimeFormatter.ofPattern("LLL yyyy", RU));
    }
}
