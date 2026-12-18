package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

/**
 * Универсальная модальная форма. submit(): reader выполняется в UI-потоке (читает поля и валидирует —
 * AppException показывается в форме), возвращённая работа — в фоновом потоке; диалог закрывается при успехе.
 */
public final class Form {
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final Label error = new Label();
    private int row = 0;

    public Form(String title) {
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (Navigator.stage() != null) dialog.initOwner(Navigator.stage());
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(8, 4, 8, 4));
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        error.setMaxWidth(420);
        dialog.getDialogPane().setContent(new VBox(8, grid, error));
        dialog.getDialogPane().getStylesheets().add(Navigator.css());
        dialog.getDialogPane().getStyleClass().add("dialog-dark");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    }

    /** Для длинных форм (например, лимиты по категориям). */
    public Form tall() {
        ScrollPane sp = new ScrollPane(new VBox(8, grid, error));
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(460);
        sp.setPrefViewportWidth(460);
        dialog.getDialogPane().setContent(sp);
        return this;
    }

    public <N extends Node> N add(String label, N node) {
        grid.add(new Label(label), 0, row);
        grid.add(node, 1, row);
        GridPane.setHgrow(node, Priority.ALWAYS);
        row++;
        return node;
    }

    public TextField text(String label, String initial) {
        TextField t = new TextField(initial == null ? "" : initial);
        t.setPrefColumnCount(22);
        return add(label, t);
    }

    public DatePicker date(String label, LocalDate initial) {
        DatePicker d = new DatePicker(initial);
        d.setMaxWidth(Double.MAX_VALUE);
        return add(label, d);
    }

    public CheckBox check(String label, boolean initial) {
        CheckBox c = new CheckBox();
        c.setSelected(initial);
        return add(label, c);
    }

    public void note(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        l.setMaxWidth(420);
        grid.add(l, 0, row++, 2, 1);
    }

    public void submit(Supplier<Callable<?>> reader, Runnable onSuccess) {
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText("Сохранить");
        ok.getStyleClass().add("btn-primary");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Отмена");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            ev.consume();
            error.setText("");
            Callable<?> work;
            try {
                work = reader.get();
            } catch (AppException ex) {
                error.setText(ex.getMessage());
                return;
            }
            ok.setDisable(true);
            Async.run(work, r -> {
                dialog.setResult(ButtonType.OK);
                dialog.close();
                onSuccess.run();
            }, ex -> {
                ok.setDisable(false);
                error.setText(Ui.message(ex));
            });
        });
        dialog.show();
    }
}
