package com.coinkeeper.scheduler;

import com.coinkeeper.model.Frequency;

import java.time.LocalDate;

/** Даты повторяющихся операций. Отсчёт всегда от даты начала — без «дрейфа» 31 → 28 → 28. */
public final class Recurrence {
    private Recurrence() {}

    public static LocalDate occurrence(LocalDate start, Frequency f, int interval, long index) {
        long n = index * interval;
        return switch (f) {
            case DAILY -> start.plusDays(n);
            case WEEKLY -> start.plusWeeks(n);
            case MONTHLY -> start.plusMonths(n);
            case YEARLY -> start.plusYears(n);
        };
    }

    /** Первая дата повторения строго после заданной. */
    public static LocalDate nextAfter(LocalDate start, Frequency f, int interval, LocalDate date) {
        long i = 0;
        LocalDate d = start;
        while (!d.isAfter(date)) {
            i++;
            d = occurrence(start, f, interval, i);
        }
        return d;
    }
}
