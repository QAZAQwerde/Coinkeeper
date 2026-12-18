package com.coinkeeper.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public final class Navigator {
    private static Stage stage;

    private Navigator() {}

    public static void init(Stage s) { stage = s; }

    public static Stage stage() { return stage; }

    public static String css() {
        return Navigator.class.getResource("/css/coinkeeper.css").toExternalForm();
    }

    public static void showLogin() { show("/fxml/login.fxml", "CoinKeeper — Вход", 520, 640); }

    public static void showRegister() { show("/fxml/register.fxml", "CoinKeeper — Регистрация", 520, 720); }

    public static void showMain() { show("/fxml/main.fxml", "CoinKeeper", 1280, 800); }

    private static void show(String fxml, String title, double w, double h) {
        try {
            Parent root = FXMLLoader.load(Navigator.class.getResource(fxml));
            Scene scene = new Scene(root, w, h);
            scene.getStylesheets().add(css());
            stage.setTitle(title);
            stage.setScene(scene);
            stage.setMinWidth(Math.min(w, 960));
            stage.setMinHeight(Math.min(h, 640));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось загрузить экран " + fxml, e);
        }
    }
}
