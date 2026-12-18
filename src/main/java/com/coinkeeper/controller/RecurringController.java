package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Frequency;
import com.coinkeeper.model.RecurringRule;
import com.coinkeeper.model.TxType;
import com.coinkeeper.service.AccountService;
import com.coinkeeper.service.CategoryService;
import com.coinkeeper.service.RecurringService;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

public class RecurringController extends View {
    private record Data(List<RecurringRule> rules, List<Account> accounts, List<Category> categories) { }

    private final RecurringService service = new RecurringService();
    private final AccountService accountService = new AccountService();
    private final CategoryService categoryService = new CategoryService();
    private final TableView<RecurringRule> table = Ui.table("Правил нет");
    private final Button toggleBtn = Ui.button("Приостановить", this::toggle);
    private List<Account> accounts = List.of();
    private List<Category> categories = List.of();

    public RecurringController() {
        table.getColumns().add(Ui.col("Название", 180, (RecurringRule r) -> r.title()));
        table.getColumns().add(Ui.col("Тип", 80, (RecurringRule r) -> r.type() == TxType.INCOME ? "Доход" : "Расход"));
        table.getColumns().add(Ui.colRight("Сумма", 130, (RecurringRule r) -> Fmt.money(r.amount(), r.currency())));
        table.getColumns().add(Ui.col("Счёт / категория", 200, (RecurringRule r) -> r.accountName() + " / " + r.categoryName()));
        table.getColumns().add(Ui.col("Частота", 120, (RecurringRule r) -> "каждые " + r.interval() + " (" + r.frequency() + ")"));
        table.getColumns().add(Ui.col("Следующая", 100, (RecurringRule r) -> Fmt.date(r.nextRun())));
        table.getColumns().add(Ui.col("Статус", 100, (RecurringRule r) -> r.active() ? "Активно" : "Остановлено"));
        var sel = table.getSelectionModel().selectedItemProperty();
        toggleBtn.disableProperty().bind(sel.isNull());
        sel.addListener((o, a, b) -> toggleBtn.setText(b != null && !b.active() ? "Возобновить" : "Приостановить"));
        VBox page = new VBox(12, Ui.title("Recurring Payments"),
                Ui.toolbar(Ui.primary("+ Правило", this::openForm), toggleBtn, Ui.spacerLabel(),
                        Ui.button("Проверить пропущенные запуски", this::runNow)),
                table);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        load(() -> new Data(service.list(), accountService.listActive(), categoryService.list(null)), d -> {
            accounts = d.accounts();
            categories = d.categories();
            table.getItems().setAll(d.rules());
        });
    }

    private void toggle() {
        RecurringRule r = table.getSelectionModel().getSelectedItem();
        if (r == null) return;
        Async.run(() -> { service.setActive(r.id(), !r.active()); return true; }, ok -> refresh());
    }

    private void runNow() {
        Async.run(service::processDue, res -> {
            String msg = "Создано операций: " + res.generated();
            if (!res.errors().isEmpty()) msg += "\n\nНе удалось:\n" + String.join("\n", res.errors());
            Ui.info("Повторяющиеся платежи", msg);
            refresh();
        });
    }

    private void openForm() {
        Form f = new Form("Новое повторяющееся правило");
        TextField title = f.text("Название", "");
        ComboBox<TxType> type = f.add("Тип", Ui.combo(List.of(TxType.EXPENSE, TxType.INCOME),
                t -> t == TxType.INCOME ? "Доход" : "Расход", "Выберите…"));
        ComboBox<Account> acc = f.add("Счёт", Ui.combo(accounts, Account::toString, "Выберите…"));
        ComboBox<Category> cat = f.add("Категория", Ui.combo(List.of(), Category::toString, "Выберите…"));
        TextField amount = f.text("Сумма (в валюте счёта)", "");
        ComboBox<Frequency> freq = f.add("Частота", Ui.combo(List.of(Frequency.values()), Frequency::name, "Выберите…"));
        TextField interval = f.text("Каждые N периодов", "1");
        var start = f.date("Начало", DateUtil.today());
        var end = f.date("Окончание (необязательно)", null);
        type.valueProperty().addListener((o, a, t) -> {
            cat.setItems(FXCollections.observableArrayList(categories.stream().filter(c -> c.type() == t).toList()));
            cat.setValue(null);
        });
        type.setValue(TxType.EXPENSE);
        freq.setValue(Frequency.MONTHLY);
        f.submit(() -> {
            if (type.getValue() == null || acc.getValue() == null || cat.getValue() == null || freq.getValue() == null)
                throw new AppException("Заполните тип, счёт, категорию и частоту");
            var amt = Parse.decimal(amount.getText(), "Сумма");
            int n;
            try { n = Integer.parseInt(interval.getText().trim()); } catch (NumberFormatException e) { throw new AppException("Интервал — целое число"); }
            var s = Parse.date(start.getValue(), "Начало");
            var e = end.getValue();
            String t = title.getText();
            TxType ty = type.getValue();
            Frequency fr = freq.getValue();
            long a = acc.getValue().id(), c = cat.getValue().id();
            return () -> service.create(t, ty, amt, a, c, fr, n, s, e);
        }, this::refresh);
    }
}
