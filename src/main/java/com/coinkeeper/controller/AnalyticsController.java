package com.coinkeeper.controller;

import com.coinkeeper.service.AnalyticsService;
import com.coinkeeper.service.AnalyticsService.PeriodReport;
import com.coinkeeper.service.AnalyticsService.Summary;
import com.coinkeeper.util.Fmt;
import javafx.geometry.Insets;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

public class AnalyticsController extends View {
    private record MonthRow(YearMonth month, BigDecimal income, BigDecimal expense) { }

    private final AnalyticsService analytics = new AnalyticsService();
    private final VBox body = new VBox(16);
    private final PeriodBar period = new PeriodBar(this::refresh);

    public AnalyticsController() {
        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(14, Ui.title("Analytics"), period, sp);
        VBox.setVgrow(sp, Priority.ALWAYS);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        LocalDate from = period.from(), to = period.to();
        if (from == null || to == null || to.isBefore(from)) return;
        load(() -> analytics.report(from, to), this::render);
    }

    private static String delta(BigDecimal cur, BigDecimal prev, String currency) {
        BigDecimal diff = cur.subtract(prev);
        String pct = prev.signum() == 0 ? "" : " (" + (diff.signum() >= 0 ? "+" : "")
                + diff.multiply(BigDecimal.valueOf(100)).divide(prev, 1, RoundingMode.HALF_UP) + "%)";
        return "к пред. периоду: " + (diff.signum() >= 0 ? "+" : "") + Fmt.money(diff, currency) + pct;
    }

    private VBox stat(String title, BigDecimal value, BigDecimal prev, String cur, String style) {
        Label v = new Label(Fmt.money(value, cur));
        v.getStyleClass().addAll("stat-value", style);
        Label d = new Label(delta(value, prev, cur));
        d.getStyleClass().add("muted");
        Label t = new Label(title);
        t.getStyleClass().add("muted");
        VBox card = Ui.card(t, v, d);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private void render(PeriodReport r) {
        body.getChildren().clear();
        if (!r.warnings().isEmpty()) {
            Label w = new Label("⚠ " + String.join("\n", r.warnings()));
            w.getStyleClass().add("warning-label");
            w.setWrapText(true);
            body.getChildren().add(w);
        }
        String cur = r.baseCurrency();
        Summary c = r.current(), p = r.previous();
        body.getChildren().add(new HBox(12, stat("Доходы", c.income(), p.income(), cur, "income"),
                stat("Расходы", c.expense(), p.expense(), cur, "expense"),
                stat("Баланс периода", c.net(), p.net(), cur, c.net().signum() >= 0 ? "income" : "expense")));

        VBox pieCard = Ui.card(Ui.section("Структура расходов"));
        HBox.setHgrow(pieCard, Priority.ALWAYS);
        if (r.expensesByCategory().isEmpty()) {
            pieCard.getChildren().add(Ui.empty("Нет расходов за период"));
        } else {
            PieChart pie = new PieChart();
            pie.setAnimated(false);
            pie.setLegendVisible(false);
            pie.setPrefHeight(300);
            for (Map.Entry<String, BigDecimal> e : r.expensesByCategory().entrySet()) {
                PieChart.Data d = new PieChart.Data(e.getKey(), e.getValue().doubleValue());
                String color = r.categoryColors().get(e.getKey());
                if (color != null) d.nodeProperty().addListener((o, a, n) -> { if (n != null) n.setStyle("-fx-pie-color: " + color + ";"); });
                pie.getData().add(d);
            }
            pieCard.getChildren().add(pie);
        }
        VBox barCard = Ui.card(Ui.section("Динамика за 12 месяцев"));
        HBox.setHgrow(barCard, Priority.ALWAYS);
        if (r.monthly().isEmpty()) barCard.getChildren().add(Ui.empty("Нет данных"));
        else barCard.getChildren().add(DashboardController.monthlyChart(r.monthly()));
        body.getChildren().add(new HBox(12, pieCard, barCard));

        TableView<MonthRow> months = Ui.table("Нет данных");
        months.getColumns().add(Ui.col("Месяц", 140, (MonthRow m) -> Fmt.month(m.month())));
        months.getColumns().add(Ui.colRight("Доходы", 160, (MonthRow m) -> Fmt.money(m.income(), cur)));
        months.getColumns().add(Ui.colRight("Расходы", 160, (MonthRow m) -> Fmt.money(m.expense(), cur)));
        months.getColumns().add(Ui.colRight("Итог", 160, (MonthRow m) -> Fmt.money(m.income().subtract(m.expense()), cur)));
        r.monthly().descendingMap().forEach((k, v) -> months.getItems().add(new MonthRow(k, v[0], v[1])));
        months.setPrefHeight(300);
        body.getChildren().add(Ui.card(Ui.section("Статистика по месяцам"), months));
    }
}
