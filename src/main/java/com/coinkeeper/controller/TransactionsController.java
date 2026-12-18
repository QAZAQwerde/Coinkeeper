package com.coinkeeper.controller;

import com.coinkeeper.dto.TransactionFilter;
import com.coinkeeper.dto.TransactionRequest;
import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Account;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.service.AccountService;
import com.coinkeeper.service.CategoryService;
import com.coinkeeper.service.TransactionService;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class TransactionsController extends View {
    private record Data(List<Transaction> txs, List<Account> accounts, List<Category> categories) { }

    private final TransactionService service = new TransactionService();
    private final AccountService accountService = new AccountService();
    private final CategoryService categoryService = new CategoryService();

    private final TextField search = new TextField();
    private final DatePicker from = new DatePicker();
    private final DatePicker to = new DatePicker();
    private final ComboBox<TxType> typeBox = Ui.combo(java.util.Arrays.asList(null, TxType.INCOME, TxType.EXPENSE),
            t -> t == TxType.INCOME ? "Доходы" : "Расходы", "Все типы");
    private final ComboBox<Account> accountBox = Ui.combo(List.of(), Account::toString, "Все счета");
    private final ComboBox<Category> categoryBox = Ui.combo(List.of(), Category::toString, "Все категории");
    private final ComboBox<TransactionFilter.Sort> sortBox = Ui.combo(List.of(TransactionFilter.Sort.values()), s -> switch (s) {
        case DATE_DESC -> "Дата ↓";
        case DATE_ASC -> "Дата ↑";
        case AMOUNT_DESC -> "Сумма ↓";
        case AMOUNT_ASC -> "Сумма ↑";
    }, null);
    private final TableView<Transaction> table = Ui.table("Операций нет — добавьте первую");
    private final Button editBtn = Ui.button("Изменить", this::edit);
    private final Button deleteBtn = Ui.danger("Удалить", this::delete);

    private List<Account> accounts = List.of();
    private List<Category> categories = List.of();
    private boolean filling;
    private final Map<Long, String> colorById = new HashMap<>();

    public TransactionsController() {
        search.setPromptText("Поиск по описанию или категории");
        search.setPrefColumnCount(22);
        from.setPromptText("С даты");
        to.setPromptText("По дату");
        sortBox.getSelectionModel().select(TransactionFilter.Sort.DATE_DESC);

        table.getColumns().add(Ui.col("Дата", 95, (Transaction t) -> Fmt.date(t.day())));
        table.getColumns().add(Ui.col("Тип", 80, (Transaction t) -> t.type() == TxType.INCOME ? "Доход" : "Расход"));
        table.getColumns().add(categoryColumn());
        table.getColumns().add(Ui.col("Счёт", 140, (Transaction t) -> t.accountName()));
        table.getColumns().add(Ui.col("Описание", 220, (Transaction t) -> t.description() == null ? "" : t.description()));
        TableColumn<Transaction, String> amountCol = Ui.colRight("Сумма", 140, (Transaction t) ->
                (t.type() == TxType.INCOME ? "+" : "−") + Fmt.money(t.amount(), t.currency()));
        Ui.colorAmounts(amountCol);
        table.getColumns().add(amountCol);
        table.getColumns().add(Ui.colRight("В осн. валюте", 150, (Transaction t) -> Fmt.money(t.amountBase(), t.baseCurrency())));
        editBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.setOnMouseClicked(e -> { if (e.getClickCount() == 2) edit(); });

        Runnable reload = () -> { if (!filling) refresh(); };
        search.setOnAction(e -> reload.run());
        from.setOnAction(e -> reload.run());
        to.setOnAction(e -> reload.run());
        typeBox.setOnAction(e -> reload.run());
        accountBox.setOnAction(e -> reload.run());
        categoryBox.setOnAction(e -> reload.run());
        sortBox.setOnAction(e -> reload.run());

        HBox row1 = Ui.toolbar(search, from, to, Ui.spacerLabel(), Ui.primary("+ Операция", () -> openForm(null)), editBtn, deleteBtn);
        HBox row2 = Ui.toolbar(typeBox, accountBox, categoryBox, sortBox);
        VBox page = new VBox(12, Ui.title("Transactions"), row1, row2, table);
        page.setPadding(new Insets(24));
        mount(page);
    }

    /** Категория с цветной точкой — цвет задан пользователем в разделе Categories. */
    private TableColumn<Transaction, String> categoryColumn() {
        TableColumn<Transaction, String> col = Ui.col("Категория", 160, (Transaction t) -> t.categoryName());
        col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Transaction t = getTableRow() == null ? null : getTableRow().getItem();
                String color = t == null ? null : colorById.get(t.categoryId());
                setText(item);
                setGraphic(new Circle(5, Color.web(color == null ? "#9AAAC0" : color)));
                setGraphicTextGap(8);
            }
        });
        return col;
    }

    private TransactionFilter filter() {
        return new TransactionFilter(search.getText(), from.getValue(), to.getValue(), typeBox.getValue(),
                accountBox.getValue() == null ? null : accountBox.getValue().id(),
                categoryBox.getValue() == null ? null : categoryBox.getValue().id(),
                sortBox.getValue() == null ? TransactionFilter.Sort.DATE_DESC : sortBox.getValue());
    }

    @Override
    public void refresh() {
        TransactionFilter f = filter();
        load(() -> new Data(service.search(f), accountService.listWithBalances().stream().map(b -> b.account()).toList(),
                categoryService.list(null)), d -> {
            accounts = d.accounts();
            categories = d.categories();
            colorById.clear();
            for (Category c : categories) if (c.color() != null) colorById.put(c.id(), c.color());
            fillFilterBoxes();
            table.getItems().setAll(d.txs());
        });
    }

    /** Заполняем списки фильтров один раз (сохраняя выбор), не вызывая повторную загрузку. */
    private void fillFilterBoxes() {
        if (accountBox.getItems().size() == accounts.size() + 1 && categoryBox.getItems().size() == categories.size() + 1) return;
        filling = true;
        Account selA = accountBox.getValue();
        Category selC = categoryBox.getValue();
        List<Account> la = new ArrayList<>();
        la.add(null);
        la.addAll(accounts);
        accountBox.setItems(FXCollections.observableArrayList(la));
        accountBox.setValue(selA);
        List<Category> lc = new ArrayList<>();
        lc.add(null);
        lc.addAll(categories);
        categoryBox.setItems(FXCollections.observableArrayList(lc));
        categoryBox.setValue(selC);
        filling = false;
    }

    private void edit() {
        Transaction t = table.getSelectionModel().getSelectedItem();
        if (t != null) openForm(t);
    }

    private void delete() {
        Transaction t = table.getSelectionModel().getSelectedItem();
        if (t == null || !Ui.confirm("Удалить операцию «" + (t.description() == null ? t.categoryName() : t.description()) + "»?")) return;
        Async.run(() -> { service.delete(t.id()); return true; }, ok -> refresh());
    }

    private static <T> T byId(List<T> list, long id, Function<T, Long> idOf) {
        return list.stream().filter(x -> idOf.apply(x) == id).findFirst().orElse(null);
    }

    private void openForm(Transaction existing) {
        Form f = new Form(existing == null ? "Новая операция" : "Редактирование операции");
        ComboBox<TxType> type = f.add("Тип", Ui.combo(List.of(TxType.EXPENSE, TxType.INCOME),
                t -> t == TxType.INCOME ? "Доход" : "Расход", "Выберите…"));
        ComboBox<Account> acc = f.add("Счёт", Ui.combo(accounts.stream().filter(Account::active).toList(),
                Account::toString, "Выберите…"));
        ComboBox<Category> cat = f.add("Категория", Ui.combo(List.of(), Category::toString, "Выберите…"));
        TextField amount = f.text("Сумма (в валюте счёта)", existing == null ? "" : existing.amount().toPlainString());
        DatePicker date = f.date("Дата", existing == null ? com.coinkeeper.util.DateUtil.today() : existing.day());
        TextField desc = f.text("Описание", existing == null ? "" : existing.description());

        type.valueProperty().addListener((o, a, t) -> {
            cat.setItems(FXCollections.observableArrayList(categories.stream().filter(c -> c.type() == t).toList()));
            cat.setValue(null);
        });
        if (existing != null) {
            type.setValue(existing.type());
            acc.setValue(byId(accounts, existing.accountId(), Account::id));
            cat.setValue(byId(categories, existing.categoryId(), Category::id));
        } else {
            type.setValue(TxType.EXPENSE);
        }

        f.submit(() -> {
            if (type.getValue() == null) throw new AppException("Выберите тип операции");
            if (acc.getValue() == null) throw new AppException("Выберите счёт");
            if (cat.getValue() == null) throw new AppException("Выберите категорию");
            var req = new TransactionRequest(existing == null ? null : existing.id(), acc.getValue().id(),
                    cat.getValue().id(), type.getValue(), Parse.decimal(amount.getText(), "Сумма"),
                    Parse.date(date.getValue(), "Дата"), desc.getText());
            return () -> service.save(req);
        }, this::refresh);
    }
}
