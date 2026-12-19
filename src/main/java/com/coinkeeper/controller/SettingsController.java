package com.coinkeeper.controller;

import com.coinkeeper.model.Currency;
import com.coinkeeper.model.ExchangeRate;
import com.coinkeeper.model.User;
import com.coinkeeper.security.Session;
import com.coinkeeper.service.AuthService;
import com.coinkeeper.service.CurrencyService;
import com.coinkeeper.util.DateUtil;
import com.coinkeeper.util.Fmt;
import com.coinkeeper.util.Parse;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class SettingsController extends View {
    private record Data(List<Currency> currencies, List<ExchangeRate> rates) { }

    private final AuthService auth = new AuthService();
    private final CurrencyService currencyService = new CurrencyService();

    private final TextField name = new TextField();
    private final ComboBox<String> baseCurrency = new ComboBox<>();
    private final ComboBox<String> dateFormat = new ComboBox<>(FXCollections.observableArrayList(AuthService.DATE_FORMATS));
    private final TextField thresholds = new TextField();
    private final Label profileMsg = new Label();

    private final ComboBox<String> rateBase = new ComboBox<>();
    private final ComboBox<String> rateQuote = new ComboBox<>();
    private final TextField rateValue = new TextField();
    private final DatePicker rateDate = new DatePicker(DateUtil.today());
    private final Label rateMsg = new Label();
    private final TableView<ExchangeRate> rates = Ui.table("Курсов пока нет — добавьте хотя бы один");

    public SettingsController() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        g.addRow(0, new Label("Имя"), name);
        g.addRow(1, new Label("Основная валюта"), baseCurrency);
        g.addRow(2, new Label("Формат даты"), dateFormat);
        g.addRow(3, new Label("Пороги уведомлений, %"), thresholds);
        name.setPrefColumnCount(24);
        thresholds.setPromptText("70, 90, 100");
        profileMsg.setWrapText(true);
        Label hint = new Label("При смене основной валюты прежние операции не пересчитываются заново: "
                + "они хранят суммы на момент создания и при необходимости конвертируются по историческим курсам.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        VBox profile = Ui.card(Ui.section("Профиль и уведомления"), g, hint, Ui.toolbar(Ui.primary("Сохранить", this::saveProfile)), profileMsg);

        rateValue.setPromptText("Курс: 1 базовая = X котируемой");
        rateMsg.setWrapText(true);
        rates.getColumns().add(Ui.col("Дата", 100, (ExchangeRate r) -> Fmt.date(r.date())));
        rates.getColumns().add(Ui.col("Пара", 120, (ExchangeRate r) -> r.base() + " → " + r.quote()));
        rates.getColumns().add(Ui.colRight("Курс", 160, (ExchangeRate r) -> Fmt.number(r.rate())));
        rates.getColumns().add(Ui.col("Источник", 100, (ExchangeRate r) -> r.source() == null ? "" : r.source()));
        rates.setPrefHeight(260);
        Label rateHint = new Label("Курсы вводятся вручную. Без курса операции в чужой валюте не создаются — ошибка вместо подстановки 1.");
        rateHint.getStyleClass().add("muted");
        rateHint.setWrapText(true);
        VBox rateCard = Ui.card(Ui.section("Курсы валют"), rateHint,
                Ui.toolbar(rateBase, new Label("→"), rateQuote, rateValue, rateDate, Ui.primary("Добавить курс", this::saveRate)),
                rateMsg, rates);

        VBox body = new VBox(16, profile, rateCard);
        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("transparent-scroll");
        VBox page = new VBox(14, Ui.title("Настройки"), sp);
        VBox.setVgrow(sp, Priority.ALWAYS);
        page.setPadding(new Insets(24));
        mount(page);
    }

    @Override
    public void refresh() {
        load(() -> new Data(currencyService.all(), currencyService.recentRates()), d -> {
            List<String> codes = d.currencies().stream().map(Currency::code).toList();
            User u = Session.user();
            name.setText(u.fullName());
            baseCurrency.setItems(FXCollections.observableArrayList(codes));
            baseCurrency.setValue(u.baseCurrency());
            dateFormat.setValue(u.dateFormat());
            thresholds.setText(u.alertThresholds().replace(",", ", "));
            rateBase.setItems(FXCollections.observableArrayList(codes));
            rateQuote.setItems(FXCollections.observableArrayList(codes));
            rates.getItems().setAll(d.rates());
        });
    }

    private void saveProfile() {
        String n = name.getText(), c = baseCurrency.getValue(), t = thresholds.getText(), f = dateFormat.getValue();
        profileMsg.getStyleClass().remove("error-label");
        Async.run(() -> { auth.updateProfile(n, c, t, f); return true; },
                ok -> { profileMsg.setText("Сохранено"); profileMsg.getStyleClass().add("income"); refresh(); },
                ex -> { profileMsg.getStyleClass().remove("income"); profileMsg.getStyleClass().add("error-label"); profileMsg.setText(Ui.message(ex)); });
    }

    private void saveRate() {
        rateMsg.getStyleClass().removeAll("error-label", "income");
        try {
            String b = rateBase.getValue(), q = rateQuote.getValue();
            var value = Parse.decimal(rateValue.getText(), "Курс");
            var date = rateDate.getValue();
            Async.run(() -> { currencyService.setRate(b, q, value, date); return true; },
                    ok -> { rateMsg.setText("Курс сохранён"); rateMsg.getStyleClass().add("income"); rateValue.clear(); refresh(); },
                    ex -> { rateMsg.getStyleClass().add("error-label"); rateMsg.setText(Ui.message(ex)); });
        } catch (RuntimeException ex) {
            rateMsg.getStyleClass().add("error-label");
            rateMsg.setText(Ui.message(ex));
        }
    }
}
