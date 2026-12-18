package com.coinkeeper.controller;

import com.coinkeeper.dto.TransactionFilter;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.AccountBalance;
import com.coinkeeper.model.AccountType;
import com.coinkeeper.model.Currency;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.Transfer;
import com.coinkeeper.model.TxType;
import com.coinkeeper.service.AccountService;
import com.coinkeeper.service.CurrencyService;
import com.coinkeeper.service.TransactionService;
import com.coinkeeper.service.TransferService;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Экран «Accounts»: список счетов с балансами, создание и редактирование счетов,
 * деактивация, история операций по счёту и переводы между своими счетами.
 */
public class AccountsController extends View {
    private record Data(List<AccountBalance> accounts, List<Transfer> transfers, List<Currency> currencies) { }

    private final AccountService service = new AccountService();
    private final TransferService transferService = new TransferService();
    private final TransactionService txService = new TransactionService();
    private final CurrencyService currencyService = new CurrencyService();

    private final TableView<AccountBalance> table = Ui.table("Счетов нет — создайте первый");
    private final TableView<Transfer> transfers = Ui.table("Переводов нет");
    private final Button editBtn = Ui.button("Изменить", this::edit);
    private final Button toggleBtn = Ui.button("Деактивировать", this::toggle);
    private final Button historyBtn = Ui.button("История", this::history);
    private final Button delTransfer = Ui.danger("Удалить перевод", this::deleteTransfer);
    private List<AccountBalance> balances = List.of();
    private List<Currency> currencies = List.of();

    public AccountsController() {
        table.getColumns().add(Ui.col("Название", 200, (AccountBalance b) -> b.account().name()));
        table.getColumns().add(Ui.col("Тип", 140, (AccountBalance b) -> typeLabel(b.account().type())));
        table.getColumns().add(Ui.col("Валюта", 80, (AccountBalance b) -> b.account().currency()));
        table.getColumns().add(Ui.colRight("Баланс", 180, (AccountBalance b) -> Fmt.money(b.balance(), b.account().currency())));
        table.getColumns().add(Ui.col("Статус", 120, (AccountBalance b) -> b.account().active() ? "Активен" : "Деактивирован"));
        table.setPrefHeight(260);

        transfers.getColumns().add(Ui.col("Дата", 95, (Transfer t) -> Fmt.date(t.date())));
        transfers.getColumns().add(Ui.col("Откуда", 160, (Transfer t) -> t.fromName()));
        transfers.getColumns().add(Ui.col("Куда", 160, (Transfer t) -> t.toName()));
        transfers.getColumns().add(Ui.colRight("Списано", 150, (Transfer t) -> Fmt.money(t.fromAmount(), t.fromCurrency())));
        transfers.getColumns().add(Ui.colRight("Зачислено", 150, (Transfer t) -> Fmt.money(t.toAmount(), t.toCurrency())));
        transfers.getColumns().add(Ui.colRight("Курс", 110, (Transfer t) -> Fmt.number(t.rate())));
        transfers.setPrefHeight(200);

        var sel = table.getSelectionModel().selectedItemProperty();
        editBtn.disableProperty().bind(sel.isNull());
        toggleBtn.disableProperty().bind(sel.isNull());
        historyBtn.disableProperty().bind(sel.isNull());
        sel.addListener((o, a, b) -> toggleBtn.setText(b != null && !b.account().active() ? "Активировать" : "Деактивировать"));
        delTransfer.disableProperty().bind(transfers.getSelectionModel().selectedItemProperty().isNull());

        VBox page = new VBox(12, Ui.title("Accounts"),
                Ui.toolbar(Ui.primary("+ Счёт", () -> openForm(null)), editBtn, toggleBtn, historyBtn, Ui.spacerLabel(),
                        Ui.button("⇄ Перевод между счетами", this::openTransfer, "btn-primary")),
                table, Ui.section("Последние переводы"), transfers, Ui.toolbar(delTransfer));
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        load(() -> new Data(service.listWithBalances(), transferService.recent(), currencyService.all()), d -> {
            balances = d.accounts();
            currencies = d.currencies();
            table.getItems().setAll(d.accounts());
            transfers.getItems().setAll(d.transfers());
        });
    }

    private void edit() {
        AccountBalance b = table.getSelectionModel().getSelectedItem();
        if (b != null) openForm(b.account());
    }

    private void toggle() {
        AccountBalance b = table.getSelectionModel().getSelectedItem();
        if (b == null) return;
        boolean activate = !b.account().active();
        if (!activate && !Ui.confirm("Деактивировать счёт «" + b.account().name() + "»? История операций сохранится.")) return;
        Async.run(() -> { service.setActive(b.account().id(), activate); return true; }, ok -> refresh());
    }

    private void deleteTransfer() {
        Transfer t = transfers.getSelectionModel().getSelectedItem();
        if (t == null || !Ui.confirm("Удалить перевод? Балансы счетов будут пересчитаны.")) return;
        Async.run(() -> { transferService.delete(t.id()); return true; }, ok -> refresh());
    }

    private void history() {
        AccountBalance b = table.getSelectionModel().getSelectedItem();
        if (b == null) return;
        var filter = new TransactionFilter(null, null, null, null, b.account().id(), null, TransactionFilter.Sort.DATE_DESC);
        Async.run(() -> txService.search(filter), list -> {
            TableView<Transaction> t = Ui.table("Операций по счёту нет");
            t.getColumns().add(Ui.col("Дата", 95, (Transaction x) -> Fmt.date(x.day())));
            t.getColumns().add(Ui.col("Категория", 140, (Transaction x) -> x.categoryName()));
            t.getColumns().add(Ui.col("Описание", 200, (Transaction x) -> x.description() == null ? "" : x.description()));
            var amountCol = Ui.colRight("Сумма", 140, (Transaction x) ->
                    (x.type() == TxType.INCOME ? "+" : "−") + Fmt.money(x.amount(), x.currency()));
            Ui.colorAmounts(amountCol);
            t.getColumns().add(amountCol);
            t.getItems().setAll(list);
            t.setPrefSize(640, 420);
            Dialog<ButtonType> dlg = new Dialog<>();
            dlg.setTitle("История счёта «" + b.account().name() + "»");
            dlg.getDialogPane().setContent(t);
            dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dlg.getDialogPane().getStylesheets().add(Navigator.css());
            dlg.getDialogPane().getStyleClass().add("dialog-dark");
            dlg.show();
        });
    }

    private void openForm(Account existing) {
        Form f = new Form(existing == null ? "Новый счёт" : "Редактирование счёта");
        TextField name = f.text("Название", existing == null ? "" : existing.name());
        ComboBox<AccountType> type = f.add("Тип", Ui.combo(List.of(AccountType.values()),
                AccountsController::typeLabel, "Выберите…"));
        ComboBox<Currency> cur = f.add("Валюта", Ui.combo(currencies, Currency::code, "Выберите…"));
        TextField initial = f.text("Начальный баланс", existing == null ? "0" : existing.initialBalance().toPlainString());
        type.setValue(existing == null ? AccountType.BANK : existing.type());
        if (existing != null) {
            cur.setValue(currencies.stream().filter(c -> c.code().equals(existing.currency())).findFirst().orElse(null));
            cur.setDisable(true);   // валюта счёта не меняется
        }
        f.submit(() -> {
            var init = Parse.decimalOrNull(initial.getText(), "Начальный баланс");
            AccountType t = type.getValue();
            if (existing == null && cur.getValue() == null) throw new AppException("Выберите валюту счёта");
            String code = cur.getValue() == null ? null : cur.getValue().code();
            String n = name.getText();
            return () -> {
                if (existing == null) return service.create(n, t, code, init);
                service.update(existing.id(), n, t, init);
                return existing.id();
            };
        }, this::refresh);
    }

    private void openTransfer() {
        List<Account> active = balances.stream().map(AccountBalance::account).filter(Account::active).toList();
        Form f = new Form("Перевод между своими счетами");
        ComboBox<Account> from = f.add("Со счёта", Ui.combo(active, Account::toString, "Выберите…"));
        ComboBox<Account> to = f.add("На счёт", Ui.combo(active, Account::toString, "Выберите…"));
        TextField amount = f.text("Сумма (в валюте счёта-источника)", "");
        var date = f.date("Дата", DateUtil.today());
        TextField desc = f.text("Описание", "");
        f.note("Если валюты счетов разные, зачисляемая сумма считается по сохранённому курсу. "
                + "Перевод не является доходом или расходом.");
        f.submit(() -> {
            if (from.getValue() == null || to.getValue() == null) throw new AppException("Выберите оба счёта");
            var amt = Parse.decimal(amount.getText(), "Сумма");
            var d = Parse.date(date.getValue(), "Дата");
            long fromId = from.getValue().id(), toId = to.getValue().id();
            String text = desc.getText();
            return () -> transferService.transfer(fromId, toId, amt, d, text);
        }, this::refresh);
    }

    /** Русское название типа счёта для таблицы и формы (в базе хранится английское имя enum). */
    private static String typeLabel(AccountType t) {
        return switch (t) {
            case CASH -> "Наличные";
            case BANK -> "Банковский счёт";
            case SAVINGS -> "Накопительный";
            case OTHER -> "Другое";
        };
    }
}