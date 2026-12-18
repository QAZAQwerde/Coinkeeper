package com.coinkeeper.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

public final class PasswordHasher {
    private static final int COST = 12;
    // Для выравнивания времени ответа, когда email не найден (не раскрываем существование аккаунта).
    private static final String DUMMY = BCrypt.withDefaults().hashToString(COST, "dummy-password".toCharArray());

    private PasswordHasher() {}

    public static String hash(String password) {
        return BCrypt.withDefaults().hashToString(COST, password.toCharArray());
    }

    public static boolean verify(String password, String hash) {
        return BCrypt.verifyer().verify(password.toCharArray(), hash).verified;
    }

    public static void burnTime(String password) {
        verify(password, DUMMY);
    }
}
