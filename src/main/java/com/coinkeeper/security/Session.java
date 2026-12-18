package com.coinkeeper.security;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.User;

/** Текущая сессия. user_id ВСЕГДА берётся отсюда, а не из форм. */
public final class Session {
    private static volatile User current;

    private Session() {}

    public static void set(User user) { current = user; }
    public static void clear() { current = null; }
    public static boolean isLoggedIn() { return current != null; }

    public static User user() {
        User u = current;
        if (u == null) throw new AppException("Требуется вход в систему");
        return u;
    }

    public static long userId() { return user().id(); }
}
