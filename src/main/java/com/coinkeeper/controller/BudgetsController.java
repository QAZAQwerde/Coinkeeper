package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Currency;
import com.coinkeeper.model.TxType;
import com.coinkeeper.service.BudgetService;
import com.coinkeeper.service.BudgetService.BudgetUsage;
import com.coinkeeper.service.CategoryService;
import com.coinkeeper.service.CurrencyService;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BudgetsController extends View {
    private record Data(List<BudgetUsage> budgets, List<Category> categories, List<Currency> currencies) { }

    private final BudgetService service = new BudgetService();
    private final CategoryService categoryService = new CategoryService();
    private final CurrencyService currencyService = new CurrencyService();
    private final VBox list = new VBox(12);
    private List<Category> expenseCategories = List.of();
    private List<Currency> currencies = List.of();

    public BudgetsController() {
        ScrollPane sp = new ScrollPane(list);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(12, Ui.title("Бюджеты"), Ui.toolbar(Ui.primary("+ Бюджет", () -> openForm(null))), sp);
        VBox.setVgrow(sp, Priority.ALWAYS);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        load(() -> new Data(service.list(), categoryService.list(TxType.EXPENSE), currencyService.all()), d -> {
            expenseCategories = d.categories();
            currencies = d.currencies();
            list.getChildren().clear();
            if (d.budgets().isEmpty()) list.getChildren().add(Ui.empty("Бюджетов пока нет — создайте первый"));
            for (BudgetUsage u : d.budgets()) list.getChildren().add(card(u));
        });
    }

    private VBox card(BudgetUsage u) {
        String cur = u.budget().currency();
        Label head = new Label(u.budget().name() + "   " + Fmt.date(u.budget().start()) + " — " + Fmt.date(u.budget().end()));
        head.getStyleClass().add("row-title");
        VBox card = Ui.card(head, Bars.row("Всего", Fmt.money(u.spent(), cur) + " из " + Fmt.money(u.budget().amount(), cur)
                + "  (остаток " + Fmt.money(u.remaining(), cur) + ")", u.percent(), true));
        for (var c : u.categories()) {
            card.getChildren().add(Bars.row("• " + c.limit().categoryName(),
                    Fmt.money(c.spent(), cur) + " из " + Fmt.money(c.limit().amount(), cur), c.percent(), true));
        }
        card.getChildren().add(Ui.toolbar(Ui.button("Изменить", () -> openForm(u)),
                Ui.danger("Удалить", () -> {
                    if (Ui.confirm("Удалить бюджет «" + u.budget().name() + "»?")) {
                        Async.run(() -> { service.delete(u.budget().id()); return true; }, ok -> refresh());
                    }
                })));
        return card;
    }

    private void openForm(BudgetUsage existing) {
        Form f = new Form(existing == null ? "Новый бюджет" : "Редактирование бюджета").tall();
        var b = existing == null ? null : existing.budget();
        TextField name = f.text("Название", b == null ? "" : b.name());
        TextField amount = f.text("Общий лимит", b == null ? "" : b.amount().toPlainString());
        ComboBox<Currency> cur = f.add("Валюта", Ui.combo(currencies, Currency::code, "Выберите…"));
        var today = DateUtil.today();
        var start = f.date("Начало", b == null ? today.withDayOfMonth(1) : b.start());
        var end = f.date("Окончание", b == null ? today.withDayOfMonth(today.lengthOfMonth()) : b.end());
        cur.setValue(currencies.stream().filter(c -> c.code().equals(b == null ? "" : b.currency())).findFirst()
                .orElse(currencies.isEmpty() ? null : currencies.get(0)));
        f.note("Лимиты по категориям (необязательно). Пустое поле — без лимита. Сумма лимитов не должна превышать общий.");
        Map<Category, TextField> fields = new LinkedHashMap<>();
        for (Category c : expenseCategories) {
            String initial = "";
            if (existing != null) {
                initial = existing.categories().stream().filter(x -> x.limit().categoryId() == c.id())
                        .map(x -> x.limit().amount().toPlainString()).findFirst().orElse("");
            }
            fields.put(c, f.text(c.name(), initial));
        }
        f.submit(() -> {
            if (cur.getValue() == null) throw new AppException("Выберите валюту бюджета");
            BigDecimal total = Parse.decimal(amount.getText(), "Общий лимит");
            Map<Long, BigDecimal> limits = new LinkedHashMap<>();
            for (Map.Entry<Category, TextField> e : fields.entrySet()) {
                BigDecimal v = Parse.decimalOrNull(e.getValue().getText(), "Лимит «" + e.getKey().name() + "»");
                if (v != null) limits.put(e.getKey().id(), v);
            }
            String n = name.getText(), code = cur.getValue().code();
            var s = Parse.date(start.getValue(), "Начало");
            var en = Parse.date(end.getValue(), "Окончание");
            Long id = b == null ? null : b.id();
            return () -> service.save(id, n, total, code, s, en, limits);
        }, this::refresh);
    }
}
