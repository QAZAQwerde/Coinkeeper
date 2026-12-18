package com.coinkeeper.controller;

import com.coinkeeper.exception.AppException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Общие помощники для построения экранов. */
public final class Ui {
    private Ui() {}

    public static String message(Throwable t) {
        if (t instanceof AppException) return t.getMessage();
        return "Непредвиденная ошибка: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
    }

    public static void error(Throwable t) {
        Alert a = new Alert(Alert.AlertType.ERROR, message(t), ButtonType.OK);
        a.setHeaderText("Не удалось выполнить действие");
        style(a);
        a.show();
    }

    public static void info(String title, String text) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        a.setHeaderText(title);
        style(a);
        a.show();
    }

    public static boolean confirm(String text) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        a.setHeaderText("Подтверждение");
        style(a);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    static void style(Alert a) {
        a.getDialogPane().getStylesheets().add(Navigator.css());
        a.getDialogPane().getStyleClass().add("dialog-dark");
    }

    public static <T> TableColumn<T, String> col(String title, double width, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        return c;
    }

    public static <T> TableColumn<T, String> colRight(String title, double width, Function<T, String> f) {
        TableColumn<T, String> c = col(title, width, f);
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        c.getStyleClass().add("col-right");
        return c;

    }

    public static <T> TableView<T> table(String emptyText) {
        TableView<T> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        String title = emptyText, hint = null;
        int i = emptyText.indexOf(" — ");
        if (i > 0) {
            String h = emptyText.substring(i + 3);
            title = emptyText.substring(0, i);
            hint = Character.toUpperCase(h.charAt(0)) + h.substring(1) + ".";
        }
        t.setPlaceholder(emptyState(title, hint));
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
    }

    /** ComboBox: items могут содержать null — он показывается как nullLabel (например «Все»). */
    public static <T> ComboBox<T> combo(List<T> items, Function<T, String> label, String nullLabel) {
        ComboBox<T> cb = new ComboBox<>(FXCollections.observableArrayList(items));
        cb.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(T it, boolean empty) {
                super.updateItem(it, empty);
                setText(empty ? null : (it == null ? nullLabel : label.apply(it)));
            }
        });
        cb.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(T it, boolean empty) {
                super.updateItem(it, empty);
                setText(it == null ? nullLabel : label.apply(it));
            }
        });
        if (nullLabel != null) cb.setPromptText(nullLabel);
        cb.setMaxWidth(Double.MAX_VALUE);
        return cb;
    }

    /** Пустое состояние (SRS §7.3): заголовок + подсказка, что делать дальше. */
    public static VBox emptyState(String title, String hint) {
        Label t = new Label(title);
        t.getStyleClass().add("empty-title");
        VBox box = new VBox(6, t);
        if (hint != null) {
            Label h = new Label(hint);
            h.getStyleClass().add("muted");
            h.setWrapText(true);
            box.getChildren().add(h);
        }
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("empty-state");
        return box;
    }

    /** Окрашивает суммы: текст, начинающийся с «+», — зелёный, иначе — красный. */
    public static <T> void colorAmounts(TableColumn<T, String> column) {
        column.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("income", "expense");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                getStyleClass().add(item.startsWith("+") ? "income" : "expense");
            }
        });
    }

    public static Label empty(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }

    public static Label title(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("page-title");
        return l;
    }

    public static Label section(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    public static VBox card(Node... children) {
        VBox box = new VBox(10, children);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(16));
        return box;
    }

    public static Button button(String text, Runnable action, String... styles) {
        Button b = new Button(text);
        b.getStyleClass().addAll(styles);
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Button primary(String text, Runnable action) { return button(text, action, "btn-primary"); }

    public static Button danger(String text, Runnable action) { return button(text, action, "btn-danger"); }

    public static HBox toolbar(Node... children) {
        HBox box = new HBox(8, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Node grow(Node n) {
        HBox.setHgrow(n, Priority.ALWAYS);
        return n;
    }

    public static Label spacerLabel() {
        Label l = new Label();
        HBox.setHgrow(l, Priority.ALWAYS);
        return l;
    }
}
