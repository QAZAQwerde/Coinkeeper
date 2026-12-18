package com.coinkeeper.controller;

import javafx.scene.Node;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Базовый экран главного окна: контент + индикатор загрузки поверх. */
public abstract class View {
    private final StackPane root = new StackPane();
    private final ProgressIndicator spinner = new ProgressIndicator();

    protected View() {
        spinner.setMaxSize(48, 48);
        spinner.setVisible(false);
        spinner.setMouseTransparent(true);
    }

    protected final void mount(Node content) { root.getChildren().setAll(content, spinner); }

    public Node node() { return root; }

    /** Перезагрузить данные из БД и перерисовать экран. */
    public abstract void refresh();

    protected final <T> void load(Callable<T> work, Consumer<T> render) {
        spinner.setVisible(true);
        Async.run(work, v -> {
            spinner.setVisible(false);
            render.accept(v);
        }, e -> {
            spinner.setVisible(false);
            Ui.error(e);
        });
    }
}
