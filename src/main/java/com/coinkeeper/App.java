package com.coinkeeper;

import com.coinkeeper.controller.Async;
import com.coinkeeper.controller.Navigator;
import com.coinkeeper.database.DatabaseInitializer;
import com.coinkeeper.scheduler.RecurringScheduler;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage stage) {
        Navigator.init(stage);
        try {
            DatabaseInitializer.ensureSchema();
        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR,
                    "Не удалось подключиться к PostgreSQL или создать таблицы.\n\n"
                            + "Проверьте файл .env (COINKEEPER_DB_URL / USER / PASSWORD) и что база создана.\n\n"
                            + "Подробности: " + e.getMessage(), ButtonType.CLOSE);
            a.setHeaderText("Ошибка подключения к базе данных");
            a.showAndWait();
            return;
        }
        Navigator.showLogin();
    }

    @Override
    public void stop() {
        RecurringScheduler.stop();
        Async.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
