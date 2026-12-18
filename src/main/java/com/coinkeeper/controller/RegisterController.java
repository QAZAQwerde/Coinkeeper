package com.coinkeeper.controller;

import com.coinkeeper.model.Currency;
import com.coinkeeper.service.AuthService;
import com.coinkeeper.service.CurrencyService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class RegisterController {
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private ComboBox<String> currencyBox;
    @FXML private Label errorLabel;
    @FXML private Button registerButton;

    @FXML
    private void initialize() {
        Async.run(() -> new CurrencyService().all().stream().map(Currency::code).toList(), codes -> {
            currencyBox.setItems(FXCollections.observableArrayList(codes));
            currencyBox.getSelectionModel().select(codes.contains("KZT") ? "KZT" : codes.isEmpty() ? null : codes.get(0));
        });
    }

    @FXML
    private void onRegister() {
        String name = nameField.getText(), email = emailField.getText();
        String pwd = passwordField.getText(), confirm = confirmField.getText();
        String currency = currencyBox.getValue();
        errorLabel.setText("");
        registerButton.setDisable(true);
        Async.run(() -> new AuthService().register(name, email, pwd, confirm, currency),
                user -> Navigator.showMain(),
                ex -> {
                    registerButton.setDisable(false);
                    errorLabel.setText(Ui.message(ex));
                });
    }

    @FXML
    private void onBack() { Navigator.showLogin(); }
}
