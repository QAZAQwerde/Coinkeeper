package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import com.coinkeeper.model.Category;
import com.coinkeeper.model.TxType;
import com.coinkeeper.service.CategoryService;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.List;

public class CategoriesController extends View {
    private final CategoryService service = new CategoryService();
    private final TableView<Category> table = Ui.table("Категорий нет");
    private final Button editBtn = Ui.button("Изменить", this::edit);
    private final Button deleteBtn = Ui.danger("Удалить", this::delete);

    public CategoriesController() {
        table.getColumns().add(Ui.col("Название", 220, (Category c) -> c.name()));
        table.getColumns().add(Ui.col("Тип", 110, (Category c) -> c.type() == TxType.INCOME ? "Доход" : "Расход"));
        table.getColumns().add(Ui.col("Цвет", 100, (Category c) -> c.color() == null ? "—" : c.color()));
        table.getColumns().add(Ui.col("Иконка", 100, (Category c) -> c.icon() == null ? "—" : c.icon()));
        table.getColumns().add(Ui.col("Происхождение", 130, (Category c) -> c.isDefault() ? "Стандартная" : "Своя"));
        var sel = table.getSelectionModel().selectedItemProperty();
        editBtn.disableProperty().bind(sel.isNull());
        deleteBtn.disableProperty().bind(sel.isNull());
        VBox page = new VBox(12, Ui.title("Categories"),
                Ui.toolbar(Ui.primary("+ Категория", () -> openForm(null)), editBtn, deleteBtn), table);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() { load(() -> service.list(null), items -> table.getItems().setAll(items)); }

    private void edit() {
        Category c = table.getSelectionModel().getSelectedItem();
        if (c != null) openForm(c);
    }

    private void delete() {
        Category c = table.getSelectionModel().getSelectedItem();
        if (c == null || !Ui.confirm("Удалить категорию «" + c.name() + "»? Это возможно только для неиспользуемых категорий.")) return;
        Async.run(() -> { service.delete(c.id()); return true; }, ok -> refresh());
    }

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X", (int) Math.round(c.getRed() * 255), (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }

    private void openForm(Category existing) {
        Form f = new Form(existing == null ? "Новая категория" : "Редактирование категории");
        TextField name = f.text("Название", existing == null ? "" : existing.name());
        ComboBox<TxType> type = f.add("Тип", Ui.combo(List.of(TxType.EXPENSE, TxType.INCOME),
                t -> t == TxType.INCOME ? "Доход" : "Расход", "Выберите…"));
        type.setValue(existing == null ? TxType.EXPENSE : existing.type());
        type.setDisable(existing != null);   // тип должен совпадать с типом уже созданных операций
        ColorPicker color = f.add("Цвет", new ColorPicker(existing != null && existing.color() != null
                ? Color.web(existing.color()) : Color.web("#36B9E9")));
        TextField icon = f.text("Иконка (эмодзи или название)", existing == null ? "" : existing.icon());
        f.submit(() -> {
            if (type.getValue() == null) throw new AppException("Выберите тип категории");
            String n = name.getText(), c = hex(color.getValue()), i = icon.getText();
            TxType t = type.getValue();
            return () -> {
                if (existing == null) return service.create(n, t, c, i);
                service.update(existing.id(), n, c, i);
                return existing.id();
            };
        }, this::refresh);
    }
}
