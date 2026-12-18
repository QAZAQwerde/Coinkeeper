package com.coinkeeper.controller;

import com.coinkeeper.scheduler.RecurringScheduler;
import com.coinkeeper.security.Session;
import com.coinkeeper.service.AuthService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Главное окно: боковая навигация (SRS §7.2) + область контента. */
public class MainController {
    @FXML private VBox sidebar;
    @FXML private StackPane content;

    private final List<Button> navButtons = new ArrayList<>();
    private View current;

    @FXML
    private void initialize() {
        Label brand = new Label("COINKEEPER");
        brand.getStyleClass().add("brand-small");
        sidebar.getChildren().add(brand);

        section("OVERVIEW");
        nav("▦", "Dashboard", DashboardController::new);
        section("FINANCES");
        nav("⇄", "Transactions", TransactionsController::new);
        nav("▣", "Accounts", AccountsController::new);
        nav("◫", "Categories", CategoriesController::new);
        section("PLANNING");
        nav("◔", "Budgets", BudgetsController::new);
        nav("◎", "Savings Goals", GoalsController::new);
        nav("↻", "Recurring Payments", RecurringController::new);
        section("ANALYSIS");
        nav("▤", "Analytics", AnalyticsController::new);
        nav("♥", "Financial Health", HealthController::new);
        section("SYSTEM");
        nav("◉", "Notifications", NotificationsController::new);
        nav("⚙", "Settings", SettingsController::new);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label who = new Label(Session.user().fullName() + "\n" + Session.user().email());
        who.getStyleClass().add("muted");
        Button logout = new Button("⇥   Logout");
        logout.getStyleClass().add("nav-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> logout());
        sidebar.getChildren().addAll(spacer, who, logout);

        open(navButtons.get(0), DashboardController::new);

        // проверка пропущенных повторяющихся операций: при входе и далее раз в час
        RecurringScheduler.start(result -> Platform.runLater(() -> {
            if (result.generated() > 0 && current != null) current.refresh();
            if (!result.errors().isEmpty()) {
                Ui.info("Повторяющиеся платежи", "Часть операций не создана:\n" + String.join("\n", result.errors()));
            }
        }));
    }

    private void section(String title) {
        Label l = new Label(title);
        l.getStyleClass().add("nav-section");
        sidebar.getChildren().add(l);
    }

    private void nav(String icon, String title, Supplier<View> factory) {
        Button b = new Button(icon + "   " + title);
        b.setUserData(title);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> open(b, factory));
        navButtons.add(b);
        sidebar.getChildren().add(b);
    }

    private void open(Button button, Supplier<View> factory) {
        navButtons.forEach(x -> x.getStyleClass().remove("active"));
        button.getStyleClass().add("active");
        current = factory.get();
        content.getChildren().setAll(current.node());
        current.refresh();
    }

    private void logout() {
        RecurringScheduler.stop();
        new AuthService().logout();
        Navigator.showLogin();
    }
}
