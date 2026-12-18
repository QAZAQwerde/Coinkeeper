package com.coinkeeper.controller;

import com.coinkeeper.model.Alert;
import com.coinkeeper.service.AlertService;
import com.coinkeeper.util.Fmt;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class NotificationsController extends View {
    private final AlertService service = new AlertService();
    private final ListView<Alert> list = new ListView<>();
    private final Button markBtn = Ui.button("Отметить прочитанным", this::markRead);

    public NotificationsController() {
        list.setPlaceholder(Ui.empty("Уведомлений нет"));
        list.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Alert a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText(null);
                    getStyleClass().remove("unread");
                    return;
                }
                setText((a.read() ? "" : "● ") + Fmt.date(a.createdAt()) + "   " + a.message());
                if (!a.read() && !getStyleClass().contains("unread")) getStyleClass().add("unread");
                if (a.read()) getStyleClass().remove("unread");
            }
        });
        VBox.setVgrow(list, Priority.ALWAYS);
        markBtn.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        VBox page = new VBox(12, Ui.title("Notifications"),
                Ui.toolbar(markBtn, Ui.button("Все прочитаны", this::markAll)), list);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() { load(() -> service.list(false), items -> list.getItems().setAll(items)); }

    private void markRead() {
        Alert a = list.getSelectionModel().getSelectedItem();
        if (a == null) return;
        Async.run(() -> { service.markRead(a.id()); return true; }, ok -> refresh());
    }

    private void markAll() {
        Async.run(() -> { service.markAllRead(); return true; }, ok -> refresh());
    }
}
