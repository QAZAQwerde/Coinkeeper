package com.coinkeeper.controller;

import com.coinkeeper.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    @FXML
    private void onLogin() {
        String email = emailField.getText();
        String password = passwordField.getText();
        errorLabel.setText("");
        loginButton.setDisable(true);
        Async.run(() -> new AuthService().login(email, password),
                user -> Navigator.showMain(),
                ex -> {
                    loginButton.setDisable(false);
                    errorLabel.setText(Ui.message(ex));
                });
    }

    @FXML
    private void onRegister() { Navigator.showRegister(); }
}
