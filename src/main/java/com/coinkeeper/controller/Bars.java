package com.coinkeeper.controller;

import com.coinkeeper.util.Fmt;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;

import java.math.BigDecimal;

/** Строка «название — значение + индикатор прогресса». */
public final class Bars {
    private Bars() {}

    /** spendingStyle=true: чем выше процент, тем «опаснее» (бюджеты); false: чем выше, тем лучше (цели). */
    public static VBox row(String left, String right, BigDecimal percent, boolean spendingStyle) {
        Label l = new Label(left);
        l.getStyleClass().add("row-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label r = new Label(right);
        r.getStyleClass().add("muted");
        double p = Math.max(0, Math.min(1, percent.doubleValue() / 100.0));
        ProgressBar bar = new ProgressBar(p);
        bar.setMaxWidth(Double.MAX_VALUE);
        String cls;
        if (spendingStyle) cls = percent.doubleValue() >= 100 ? "bar-danger" : percent.doubleValue() >= 70 ? "bar-warn" : "bar-ok";
        else cls = "bar-ok";
        bar.getStyleClass().add(cls);
        Label pct = new Label(Fmt.percent(percent));
        pct.getStyleClass().add("muted");
        HBox top = new HBox(8, l, spacer, r);
        top.setAlignment(Pos.CENTER_LEFT);
        HBox line = new HBox(8, Ui.grow(bar), pct);
        line.setAlignment(Pos.CENTER_LEFT);
        return new VBox(4, top, line);
    }
}
