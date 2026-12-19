package com.coinkeeper.controller;

import com.coinkeeper.service.FinancialHealthService;
import com.coinkeeper.service.FinancialHealthService.HealthReport;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;

public class HealthController extends View {
    private final FinancialHealthService service = new FinancialHealthService();
    private final VBox body = new VBox(14);
    private final PeriodBar period = new PeriodBar(this::refresh);

    public HealthController() {
        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(14, Ui.title("Финансовое здоровье"), period, sp);
        VBox.setVgrow(sp, Priority.ALWAYS);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        LocalDate from = period.from(), to = period.to();
        if (from == null || to == null || to.isBefore(from)) return;
        load(() -> service.report(from, to), this::render);
    }

    private void render(HealthReport r) {
        body.getChildren().clear();
        if (!r.warnings().isEmpty()) {
            Label w = new Label("⚠ " + String.join("\n", r.warnings()));
            w.getStyleClass().add("warning-label");
            w.setWrapText(true);
            body.getChildren().add(w);
        }
        Label score = new Label(r.score() + " / 100");
        score.getStyleClass().add("score-value");
        int diff = r.score() - (r.previousScore() == null ? r.score() : r.previousScore());
        Label change = new Label("Изменение к предыдущему периоду: " + (diff > 0 ? "+" : "") + diff);
        change.getStyleClass().add(diff >= 0 ? "income" : "expense");
        body.getChildren().add(Ui.card(Ui.section("Общий балл"), score, change));

        VBox comps = Ui.card(Ui.section("Составляющие"));
        for (var c : r.components()) {
            comps.getChildren().add(Bars.row(c.title() + " (вес " + c.weightPercent() + "%)", c.value() + " / 100",
                    BigDecimal.valueOf(c.value()), false));
            Label note = new Label(c.note());
            note.getStyleClass().add("muted");
            note.setWrapText(true);
            comps.getChildren().add(note);
        }
        body.getChildren().add(comps);

        VBox tips = Ui.card(Ui.section("Рекомендации"));
        for (String t : r.tips()) {
            Label l = new Label("• " + t);
            l.setWrapText(true);
            tips.getChildren().add(l);
        }
        body.getChildren().add(tips);

        Label disclaimer = new Label("Показатель — условная аналитическая метрика приложения "
                + "(0.35·сбережения + 0.30·бюджеты + 0.20·стабильность + 0.15·цели). Это не оценка кредитоспособности "
                + "и не финансовая рекомендация. При нехватке данных составляющая получает нейтральные 50 баллов.");
        disclaimer.getStyleClass().add("muted");
        disclaimer.setWrapText(true);
        body.getChildren().add(disclaimer);
    }
}
