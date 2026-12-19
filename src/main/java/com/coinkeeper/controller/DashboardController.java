package com.coinkeeper.controller;

import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.security.Session;
import com.coinkeeper.service.AnalyticsService;
import com.coinkeeper.service.AnalyticsService.DashboardData;
import com.coinkeeper.service.FinancialHealthService;
import com.coinkeeper.service.FinancialHealthService.HealthReport;
import com.coinkeeper.util.Fmt;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Map;

/** Главный экран: приветствие, сводка за период, графики, последние операции, бюджеты, цели, совет по Health Score. */
public class DashboardController extends View {
    private record DashData(DashboardData data, HealthReport health) { }

    private final AnalyticsService analytics = new AnalyticsService();
    private final FinancialHealthService healthService = new FinancialHealthService();
    private final VBox body = new VBox(16);
    private final PeriodBar period = new PeriodBar(this::refresh);
    private final Label greeting = Ui.title("");
    private final Label subtitle = new Label();

    public DashboardController() {
        greeting.setText(greetingText());
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(10, greeting, subtitle, period, sp);
        page.setPadding(new Insets(24));
        VBox.setVgrow(sp, Priority.ALWAYS);
        mount(page);
    }

    private static String greetingText() {
        int h = LocalTime.now().getHour();
        String part = h < 6 ? "Доброй ночи" : h < 12 ? "Доброе утро" : h < 18 ? "Добрый день" : "Добрый вечер";
        String name = Session.user().fullName().trim().split("\\s+")[0];
        return part + ", " + name + "!";
    }

    @Override
    public void refresh() {
        LocalDate from = period.from(), to = period.to();
        if (from == null || to == null || to.isBefore(from)) return;
        load(() -> {
            DashboardData d = analytics.dashboard(from, to);
            HealthReport h = null;
            try {
                h = healthService.report(from, to);
            } catch (RuntimeException ignored) {
                // карточка совета просто не показывается, остальная сводка остаётся
            }
            return new DashData(d, h);
        }, r -> render(r.data(), r.health()));
    }

    private void render(DashboardData d, HealthReport health) {
        String cur = d.baseCurrency();
        var s = d.summary();
        body.getChildren().clear();
        greeting.setText(greetingText());

        if (d.accountCount() == 0) {
            subtitle.setText("Давайте начнём: создайте первый счёт, затем добавляйте доходы и расходы.");
            body.getChildren().add(Ui.card(Ui.emptyState("Пока нет ни одного счёта",
                    "Откройте раздел «Счета» → «+ Счёт», затем добавьте операции в разделе «Операции». "
                            + "Здесь появятся баланс, графики, бюджеты и цели.")));
            return;
        }
        subtitle.setText(s.net().signum() >= 0
                ? "За выбранный период вы сохранили " + Fmt.money(s.net(), cur) + "."
                : "За выбранный период расходы превысили доходы на " + Fmt.money(s.net().negate(), cur) + ".");

        if (!d.warnings().isEmpty()) {
            Label w = new Label("⚠ " + String.join("\n", d.warnings()));
            w.getStyleClass().add("warning-label");
            w.setWrapText(true);
            body.getChildren().add(w);
        }
        if (d.unreadAlerts() > 0) {
            Label n = new Label("Непрочитанных уведомлений: " + d.unreadAlerts() + " — раздел «Уведомления»");
            n.getStyleClass().add("warning-label");
            body.getChildren().add(n);
        }
        HBox stats = new HBox(12,
                stat("Общий баланс", Fmt.money(d.totalBalance(), cur), null),
                stat("Доходы", Fmt.money(s.income(), cur), "income"),
                stat("Расходы", Fmt.money(s.expense(), cur), "expense"),
                stat("Чистые накопления", Fmt.money(s.net(), cur), s.net().signum() >= 0 ? "income" : "expense"));
        body.getChildren().add(stats);

        body.getChildren().add(new HBox(12, pieCard(d), barCard(d)));

        VBox right = new VBox(12);
        if (health != null) right.getChildren().add(healthCard(health));
        right.getChildren().addAll(budgetsCard(d), goalsCard(d));
        HBox.setHgrow(right, Priority.ALWAYS);
        VBox recent = recentCard(d);
        HBox.setHgrow(recent, Priority.ALWAYS);
        body.getChildren().add(new HBox(12, recent, right));
    }

    private VBox stat(String title, String value, String style) {
        Label t = new Label(title);
        t.getStyleClass().add("muted");
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        if (style != null) v.getStyleClass().add(style);
        VBox card = Ui.card(t, v);
        card.getStyleClass().add("stat-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox healthCard(HealthReport h) {
        Label score = new Label(h.score() + " / 100");
        score.getStyleClass().add("score-mid");
        Label tip = new Label(h.tips().get(0));
        tip.setWrapText(true);
        Label more = new Label("Подробности — раздел «Финансовое здоровье»");
        more.getStyleClass().add("muted");
        return Ui.card(Ui.section("Финансовое здоровье"), score, tip, more);
    }

    private VBox pieCard(DashboardData d) {
        VBox card = Ui.card(Ui.section("Расходы по категориям"));
        HBox.setHgrow(card, Priority.ALWAYS);
        if (d.expensesByCategory().isEmpty()) {
            card.getChildren().add(Ui.emptyState("Нет расходов за период", "Добавьте расход в разделе «Операции» или смените период."));
            return card;
        }
        PieChart pie = new PieChart();
        pie.setAnimated(false);
        pie.setLegendVisible(false);
        pie.setPrefHeight(300);
        for (Map.Entry<String, BigDecimal> e : d.expensesByCategory().entrySet()) {
            PieChart.Data data = new PieChart.Data(e.getKey(), e.getValue().doubleValue());
            String color = d.categoryColors().get(e.getKey());
            if (color != null) {
                data.nodeProperty().addListener((o, old, node) -> {
                    if (node != null) node.setStyle("-fx-pie-color: " + color + ";");
                });
            }
            pie.getData().add(data);
        }
        card.getChildren().add(pie);
        return card;
    }

    private VBox barCard(DashboardData d) {
        VBox card = Ui.card(Ui.section("Доходы и расходы по месяцам"));
        HBox.setHgrow(card, Priority.ALWAYS);
        if (d.monthly().isEmpty()) {
            card.getChildren().add(Ui.emptyState("Пока нет операций", "График появится после первых записей."));
            return card;
        }
        card.getChildren().add(monthlyChart(d.monthly()));
        return card;
    }

    static BarChart<String, Number> monthlyChart(java.util.TreeMap<YearMonth, BigDecimal[]> monthly) {
        BarChart<String, Number> chart = new BarChart<>(new CategoryAxis(), new NumberAxis());
        chart.setAnimated(false);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> inc = new XYChart.Series<>();
        inc.setName("Доходы");
        XYChart.Series<String, Number> exp = new XYChart.Series<>();
        exp.setName("Расходы");
        for (Map.Entry<YearMonth, BigDecimal[]> e : monthly.entrySet()) {
            String label = Fmt.month(e.getKey());
            inc.getData().add(new XYChart.Data<>(label, (Number) e.getValue()[0].doubleValue()));
            exp.getData().add(new XYChart.Data<>(label, (Number) e.getValue()[1].doubleValue()));
        }
        chart.getData().add(inc);
        chart.getData().add(exp);
        return chart;
    }

    private VBox recentCard(DashboardData d) {
        TableView<Transaction> table = Ui.table("Операций пока нет — добавьте первую в разделе «Операции»");
        table.getColumns().add(Ui.col("Дата", 90, (Transaction t) -> Fmt.date(t.day())));
        table.getColumns().add(Ui.col("Категория", 130, (Transaction t) -> t.categoryName()));
        table.getColumns().add(Ui.col("Описание", 150, (Transaction t) -> t.description() == null ? "" : t.description()));
        TableColumn<Transaction, String> amount = Ui.colRight("Сумма", 130, (Transaction t) ->
                (t.type() == TxType.INCOME ? "+" : "−") + Fmt.money(t.amount(), t.currency()));
        Ui.colorAmounts(amount);
        table.getColumns().add(amount);
        table.getItems().setAll(d.recent());
        table.setPrefHeight(320);
        return Ui.card(Ui.section("Последние операции"), table);
    }

    private VBox budgetsCard(DashboardData d) {
        VBox card = Ui.card(Ui.section("Бюджеты"));
        if (d.budgets().isEmpty()) card.getChildren().add(Ui.emptyState("Нет действующих бюджетов", "Создайте бюджет в разделе «Бюджеты»."));
        for (var u : d.budgets()) {
            card.getChildren().add(Bars.row(u.budget().name(),
                    Fmt.money(u.spent(), u.budget().currency()) + " / " + Fmt.money(u.budget().amount(), u.budget().currency()),
                    u.percent(), true));
        }
        return card;
    }

    private VBox goalsCard(DashboardData d) {
        VBox card = Ui.card(Ui.section("Цели накопления"));
        if (d.goals().isEmpty()) card.getChildren().add(Ui.emptyState("Нет активных целей", "Поставьте цель в разделе «Цели накопления»."));
        for (var g : d.goals()) {
            card.getChildren().add(Bars.row(g.goal().title(),
                    Fmt.money(g.saved(), g.goal().currency()) + " / " + Fmt.money(g.goal().target(), g.goal().currency()),
                    g.percent(), false));
        }
        return card;
    }
}
