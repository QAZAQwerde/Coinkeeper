package com.coinkeeper.service;

import com.coinkeeper.database.Db;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.User;
import com.coinkeeper.repository.UserRepository;
import com.coinkeeper.security.PasswordHasher;
import com.coinkeeper.security.Session;
import com.coinkeeper.validation.Validators;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AuthService {
    public static final List<String> DATE_FORMATS = List.of("dd.MM.yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy");

    private final UserRepository users = new UserRepository();
    private final CategoryService categories = new CategoryService();
    private final CurrencyService currency = new CurrencyService();

    public User register(String fullName, String email, String password, String confirm, String baseCurrency) {
        String name = Validators.required(fullName, "Имя", 100);
        String mail = Validators.email(email);
        Validators.password(password);
        if (!password.equals(confirm)) throw new AppException("Пароли не совпадают");
        if (baseCurrency == null || !currency.exists(baseCurrency)) throw new AppException("Выберите основную валюту");
        if (users.findByEmail(mail).isPresent()) throw new AppException("Пользователь с таким email уже зарегистрирован");
        String hash = PasswordHasher.hash(password);
        long id = Db.tx(() -> {
            long uid = users.insert(name, mail, hash, baseCurrency);
            categories.createDefaults(uid);
            return uid;
        });
        User u = users.findById(id).orElseThrow();
        Session.set(u);
        return u;
    }

    /** Одно и то же сообщение для неверного email и неверного пароля — не раскрываем наличие аккаунта. */
    public User login(String email, String password) {
        String mail = email == null ? "" : email.trim().toLowerCase();
        String pwd = password == null ? "" : password;
        var found = users.findByEmail(mail);
        if (found.isEmpty()) {
            PasswordHasher.burnTime(pwd);
            throw new AppException("Неверный email или пароль");
        }
        if (!PasswordHasher.verify(pwd, found.get().passwordHash())) throw new AppException("Неверный email или пароль");
        Session.set(found.get());
        return found.get();
    }

    public void logout() { Session.clear(); }

    public void updateProfile(String fullName, String baseCurrency, String thresholdsText, String dateFormat) {
        long uid = Session.userId();
        String name = Validators.required(fullName, "Имя", 100);
        if (baseCurrency == null || !currency.exists(baseCurrency)) throw new AppException("Выберите основную валюту");
        if (dateFormat == null || !DATE_FORMATS.contains(dateFormat)) throw new AppException("Неверный формат даты");
        DateTimeFormatter.ofPattern(dateFormat);
        String thresholds = normalizeThresholds(thresholdsText);
        users.updateProfile(uid, name, baseCurrency, thresholds, dateFormat);
        Session.set(users.findById(uid).orElseThrow());
    }

    /** "70, 90,100" → "70,90,100"; значения 1..999, не более 10. */
    static String normalizeThresholds(String text) {
        if (text == null || text.isBlank()) throw new AppException("Укажите хотя бы один порог уведомлений");
        List<BigDecimal> list = new ArrayList<>();
        for (String part : text.split("[,;\\s]+")) {
            if (part.isBlank()) continue;
            try {
                BigDecimal v = new BigDecimal(part.replace(',', '.'));
                if (v.compareTo(BigDecimal.ONE) < 0 || v.compareTo(BigDecimal.valueOf(999)) > 0)
                    throw new AppException("Порог должен быть от 1 до 999 %");
                list.add(v.stripTrailingZeros());
            } catch (NumberFormatException e) {
                throw new AppException("Пороги — числа через запятую, например: 70, 90, 100");
            }
        }
        if (list.isEmpty() || list.size() > 10) throw new AppException("Укажите от 1 до 10 порогов");
        list.sort(null);
        StringBuilder sb = new StringBuilder();
        for (BigDecimal v : list) sb.append(sb.length() > 0 ? "," : "").append(v.toPlainString());
        return sb.toString();
    }
}
