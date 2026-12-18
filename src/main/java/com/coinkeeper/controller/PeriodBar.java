package com.coinkeeper.controller;

import com.coinkeeper.util.DateUtil;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.util.List;

/** Выбор периода статистики: пресеты или свои даты. */
public final class PeriodBar extends HBox {
    private static final List<String> PRESETS = List.of("Текущий месяц", "Прошлый месяц", "Последние 30 дней",
            "Текущий год", "Свой период");
    private final ComboBox<String> preset = new ComboBox<>(FXCollections.observableArrayList(PRESETS));
    private final DatePicker from = new DatePicker();
    private final DatePicker to = new DatePicker();
    private boolean updating;

    public PeriodBar(Runnable onChange) {
        super(8);
        setAlignment(Pos.CENTER_LEFT);
        apply(0);
        updating = true;
        preset.getSelectionModel().select(0);
        updating = false;
        preset.setOnAction(e -> {
            if (updating) return;
            apply(preset.getSelectionModel().getSelectedIndex());
            onChange.run();
        });
        EventHandlerHolder h = new EventHandlerHolder(onChange);
        from.setOnAction(h::picked);
        to.setOnAction(h::picked);
        getChildren().addAll(new Label("Период:"), preset, from, new Label("—"), to);
    }

    public LocalDate from() { return from.getValue(); }

    public LocalDate to() { return to.getValue(); }

    private void apply(int i) {
        updating = true;
        LocalDate t = DateUtil.today();
        switch (i) {
            case 0 -> { from.setValue(t.withDayOfMonth(1)); to.setValue(t.withDayOfMonth(t.lengthOfMonth())); }
            case 1 -> {
                LocalDate p = t.minusMonths(1);
                from.setValue(p.withDayOfMonth(1));
                to.setValue(p.withDayOfMonth(p.lengthOfMonth()));
            }
            case 2 -> { from.setValue(t.minusDays(29)); to.setValue(t); }
            case 3 -> { from.setValue(t.withDayOfYear(1)); to.setValue(t.withDayOfYear(t.lengthOfYear())); }
            default -> { }
        }
        updating = false;
    }

    private final class EventHandlerHolder {
        private final Runnable onChange;
        EventHandlerHolder(Runnable onChange) { this.onChange = onChange; }

        void picked(javafx.event.ActionEvent e) {
            if (updating) return;
            updating = true;
            preset.getSelectionModel().select(4);
            updating = false;
            if (from.getValue() != null && to.getValue() != null && !to.getValue().isBefore(from.getValue())) {
                onChange.run();
            }
        }
    }
}
