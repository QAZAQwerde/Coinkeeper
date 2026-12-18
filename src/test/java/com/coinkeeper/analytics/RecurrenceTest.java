package com.coinkeeper.analytics;

import com.coinkeeper.model.Frequency;
import com.coinkeeper.scheduler.Recurrence;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RecurrenceTest {
    @Test void monthlyDoesNotDriftFromThe31st() {
        LocalDate start = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 2, 28), Recurrence.nextAfter(start, Frequency.MONTHLY, 1, start));
        assertEquals(LocalDate.of(2026, 3, 31), Recurrence.occurrence(start, Frequency.MONTHLY, 1, 2));
    }

    @Test void intervalOfNPeriods() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        assertEquals(LocalDate.of(2026, 1, 15), Recurrence.nextAfter(start, Frequency.WEEKLY, 2, start));
        assertEquals(LocalDate.of(2026, 1, 4), Recurrence.nextAfter(start, Frequency.DAILY, 3, start));
        assertEquals(LocalDate.of(2028, 1, 1), Recurrence.nextAfter(start, Frequency.YEARLY, 2, start));
    }

    @Test void nextAfterIsStrictlyAfter() {
        LocalDate start = LocalDate.of(2026, 5, 10);
        assertEquals(LocalDate.of(2026, 6, 10), Recurrence.nextAfter(start, Frequency.MONTHLY, 1, LocalDate.of(2026, 5, 10)));
        assertEquals(LocalDate.of(2026, 6, 10), Recurrence.nextAfter(start, Frequency.MONTHLY, 1, LocalDate.of(2026, 5, 25)));
    }
}
