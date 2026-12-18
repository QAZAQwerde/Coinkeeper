package com.coinkeeper.validation;

import com.coinkeeper.exception.AppException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class Validators {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    private Validators() {}

    public static String required(String v, String field, int maxLen) {
        if (v == null || v.isBlank()) throw new AppException("Поле «" + field + "» обязательно");
        String t = v.trim();
        if (t.length() > maxLen) throw new AppException("Поле «" + field + "» длиннее " + maxLen + " символов");
        return t;
    }

    public static String optional(String v, String field, int maxLen) {
        if (v == null || v.isBlank()) return null;
        String t = v.trim();
        if (t.length() > maxLen) throw new AppException("Поле «" + field + "» длиннее " + maxLen + " символов");
        return t;
    }

    public static String email(String v) {
        String t = required(v, "Email", 255).toLowerCase();
        if (!EMAIL.matcher(t).matches()) throw new AppException("Некорректный email");
        return t;
    }

    public static String password(String v) {
        if (v == null || v.length() < 8) throw new AppException("Пароль должен содержать не менее 8 символов");
        boolean letter = v.chars().anyMatch(Character::isLetter);
        boolean digit = v.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) throw new AppException("Пароль должен содержать буквы и цифры");
        return v;
    }

    public static BigDecimal positive(BigDecimal v, String field) {
        if (v == null || v.signum() <= 0) throw new AppException("Поле «" + field + "» должно быть больше нуля");
        if (v.scale() > 4) throw new AppException("Поле «" + field + "»: не более 4 знаков после запятой");
        return v;
    }

    public static String color(String v) {
        if (v == null || v.isBlank()) return null;
        if (!v.matches("^#[0-9A-Fa-f]{6}$")) throw new AppException("Цвет должен быть в формате #RRGGBB");
        return v;
    }
}
