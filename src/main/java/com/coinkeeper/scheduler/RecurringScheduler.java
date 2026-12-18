package com.coinkeeper.scheduler;

import com.coinkeeper.security.Session;
import com.coinkeeper.service.RecurringService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Фоновая проверка повторяющихся операций: при входе (сразу) и далее раз в час. */
public final class RecurringScheduler {
    private static ScheduledExecutorService executor;

    private RecurringScheduler() {}

    public static synchronized void start(Consumer<RecurringService.Result> onResult) {
        stop();
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "recurring-scheduler");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(() -> {
            try {
                if (!Session.isLoggedIn()) return;
                var result = new RecurringService().processDue();
                if (onResult != null) onResult.accept(result);
            } catch (RuntimeException ignored) {
                // следующая попытка — через час или при следующем входе
            }
        }, 0, 1, TimeUnit.HOURS);
    }

    public static synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}
