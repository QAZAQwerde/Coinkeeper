package com.coinkeeper;

/** Отдельный launcher: нужен, чтобы fat-jar с JavaFX запускался из classpath (java -jar). */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        App.main(args);
    }
}
