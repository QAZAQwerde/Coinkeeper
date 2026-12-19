package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Currency;
import com.coinkeeper.model.GoalContribution;
import com.coinkeeper.model.GoalStatus;
import com.coinkeeper.service.AccountService;
import com.coinkeeper.service.CurrencyService;
import com.coinkeeper.service.GoalService;
import com.coinkeeper.service.GoalService.GoalProgress;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class GoalsController extends View {
    private record Data(List<GoalProgress> goals, List<Account> accounts, List<Currency> currencies) { }

    private final GoalService service = new GoalService();
    private final AccountService accountService = new AccountService();
    private final CurrencyService currencyService = new CurrencyService();
    private final VBox list = new VBox(12);
    private List<Account> accounts = List.of();
    private List<Currency> currencies = List.of();

    public GoalsController() {
        ScrollPane sp = new ScrollPane(list);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(12, Ui.title("Цели накопления"), Ui.toolbar(Ui.primary("+ Цель", () -> openForm(null))), sp);
        VBox.setVgrow(sp, Priority.ALWAYS);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        load(() -> new Data(service.list(), accountService.listActive(), currencyService.all()), d -> {
            accounts = d.accounts();
            currencies = d.currencies();
            list.getChildren().clear();
            if (d.goals().isEmpty()) list.getChildren().add(Ui.empty("Целей пока нет — поставьте первую"));
            for (GoalProgress g : d.goals()) list.getChildren().add(card(g));
        });
    }

    private static String statusText(GoalStatus s) {
        return switch (s) { case ACTIVE -> "Активна"; case COMPLETED -> "Достигнута"; case CANCELLED -> "Отменена"; };
    }

    private VBox card(GoalProgress g) {
        var goal = g.goal();
        String cur = goal.currency();
        Label head = new Label(goal.title() + "  ·  " + statusText(goal.status())
                + (goal.targetDate() == null ? "" : "  ·  до " + Fmt.date(goal.targetDate())));
        head.getStyleClass().add("row-title");
        VBox card = Ui.card(head, Bars.row("Накоплено", Fmt.money(g.saved(), cur) + " из " + Fmt.money(goal.target(), cur),
                g.percent(), false));
        Label info = new Label("Осталось: " + Fmt.money(g.remaining(), cur)
                + (g.requiredPerMonth() == null ? "" : "   ·   нужно откладывать ≈ " + Fmt.money(g.requiredPerMonth(), cur) + " в месяц"));
        info.getStyleClass().add("muted");
        card.getChildren().add(info);
        boolean active = goal.status() == GoalStatus.ACTIVE;
        Button contribute = Ui.primary("Пополнить", () -> openContribute(g));
        contribute.setDisable(!active);
        Button edit = Ui.button("Изменить", () -> openForm(g));
        Button done = Ui.button("Завершить", () -> setStatus(() -> service.complete(goal.id()), "Отметить цель выполненной?"));
        done.setDisable(!active);
        Button cancel = Ui.danger("Отменить", () -> setStatus(() -> service.cancel(goal.id()), "Отменить цель?"));
        cancel.setDisable(!active);
        card.getChildren().add(Ui.toolbar(contribute, edit, Ui.button("История", () -> history(g)), done, cancel));
        return card;
    }

    private void setStatus(Runnable action, String question) {
        if (!Ui.confirm(question)) return;
        Async.run(() -> { action.run(); return true; }, ok -> refresh());
    }

    private void history(GoalProgress g) {
        Async.run(() -> service.contributions(g.goal().id()), items -> {
            TableView<GoalContribution> t = Ui.table("Пополнений нет");
            t.getColumns().add(Ui.col("Дата", 95, (GoalContribution c) -> Fmt.date(c.date())));
            t.getColumns().add(Ui.col("Счёт", 150, (GoalContribution c) -> c.accountName()));
            t.getColumns().add(Ui.colRight("Со счёта", 140, (GoalContribution c) -> Fmt.money(c.amountAccount(), c.accountCurrency())));
            t.getColumns().add(Ui.colRight("В цель", 140, (GoalContribution c) -> Fmt.money(c.amountGoal(), g.goal().currency())));
            t.getItems().setAll(items);
            t.setPrefSize(600, 360);
            Dialog<ButtonType> dlg = new Dialog<>();
            dlg.setTitle("История пополнений: " + g.goal().title());
            dlg.getDialogPane().setContent(t);
            dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dlg.getDialogPane().getStylesheets().add(Navigator.css());
            dlg.getDialogPane().getStyleClass().add("dialog-dark");
            dlg.show();
        });
    }

    private void openContribute(GoalProgress g) {
        Form f = new Form("Пополнение цели «" + g.goal().title() + "»");
        ComboBox<Account> acc = f.add("Со счёта", Ui.combo(accounts, Account::toString, "Выберите…"));
        TextField amount = f.text("Сумма (в валюте счёта)", "");
        var date = f.date("Дата", DateUtil.today());
        f.note("Пополнение — виртуальное распределение средств: баланс счёта не уменьшается.");
        f.submit(() -> {
            if (acc.getValue() == null) throw new AppException("Выберите счёт");
            var amt = Parse.decimal(amount.getText(), "Сумма");
            var d = Parse.date(date.getValue(), "Дата");
            long accId = acc.getValue().id();
            return () -> { service.contribute(g.goal().id(), accId, amt, d); return true; };
        }, this::refresh);
    }

    private void openForm(GoalProgress existing) {
        var g = existing == null ? null : existing.goal();
        Form f = new Form(g == null ? "Новая цель" : "Редактирование цели");
        TextField title = f.text("Название", g == null ? "" : g.title());
        TextField desc = f.text("Описание", g == null ? "" : g.description());
        TextField target = f.text("Целевая сумма", g == null ? "" : g.target().toPlainString());
        ComboBox<Currency> cur = f.add("Валюта цели", Ui.combo(currencies, Currency::code, "Выберите…"));
        var deadline = f.date("Дедлайн (необязательно)", g == null ? null : g.targetDate());
        if (g != null) {
            cur.setValue(currencies.stream().filter(c -> c.code().equals(g.currency())).findFirst().orElse(null));
            cur.setDisable(true);
        }
        f.submit(() -> {
            var t = Parse.decimal(target.getText(), "Целевая сумма");
            if (g == null && cur.getValue() == null) throw new AppException("Выберите валюту цели");
            String code = cur.getValue() == null ? null : cur.getValue().code();
            String ti = title.getText(), de = desc.getText();
            var dl = deadline.getValue();
            return () -> {
                if (g == null) return service.create(ti, de, t, code, dl);
                service.update(g.id(), ti, de, t, dl);
                return g.id();
            };
        }, this::refresh);
    }
}
