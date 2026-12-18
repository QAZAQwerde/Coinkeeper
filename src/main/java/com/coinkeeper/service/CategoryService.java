package com.coinkeeper.service;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.TxType;
import com.coinkeeper.repository.CategoryRepository;
import com.coinkeeper.security.Session;
import com.coinkeeper.validation.Validators;

import java.util.List;

public class CategoryService {
    private final CategoryRepository categories = new CategoryRepository();

    /** Стандартные категории нового пользователя (вызывается при регистрации внутри транзакции). */
    void createDefaults(long userId) {
        String[][] expense = {{"Продукты", "#F16B78"}, {"Транспорт", "#F5B942"}, {"Жильё", "#36B9E9"},
                {"Здоровье", "#27C98B"}, {"Развлечения", "#B58CFF"}, {"Одежда", "#FF8FB1"},
                {"Связь", "#6C8CFF"}, {"Образование", "#4FD1C5"}, {"Прочее", "#9AAAC0"}};
        String[][] income = {{"Зарплата", "#27C98B"}, {"Подработка", "#36B9E9"}, {"Подарки", "#F5B942"}, {"Прочее", "#9AAAC0"}};
        for (String[] c : expense) categories.insert(userId, c[0], TxType.EXPENSE, c[1], null, true);
        for (String[] c : income) categories.insert(userId, c[0], TxType.INCOME, c[1], null, true);
    }

    public List<Category> list(TxType typeOrNull) { return categories.findAll(Session.userId(), typeOrNull); }

    public long create(String name, TxType type, String color, String icon) {
        if (type == null) throw new AppException("Выберите тип категории");
        return categories.insert(Session.userId(), Validators.required(name, "Название", 80), type,
                Validators.color(color), Validators.optional(icon, "Иконка", 50), false);
    }

    public void update(long id, String name, String color, String icon) {
        int n = categories.update(Session.userId(), id, Validators.required(name, "Название", 80),
                Validators.color(color), Validators.optional(icon, "Иконка", 50));
        if (n == 0) throw new AppException("Категория не найдена");
    }

    /** Удалять можно только неиспользуемые категории. */
    public void delete(long id) {
        long uid = Session.userId();
        if (categories.isUsed(uid, id)) throw new AppException("Категория используется в операциях, правилах или бюджетах — удалить нельзя");
        if (categories.delete(uid, id) == 0) throw new AppException("Категория не найдена");
    }
}
