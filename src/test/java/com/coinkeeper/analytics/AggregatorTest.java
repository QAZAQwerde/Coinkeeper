package com.coinkeeper.analytics;

import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;
import com.coinkeeper.util.DateUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AggregatorTest {
    private static Transaction tx(TxType type, String cat, String amount, LocalDate day) {
        BigDecimal a = new BigDecimal(amount);
        return new Transaction(1, 1, 1, 1, null, null, type, a, "KZT", BigDecimal.ONE, a, "KZT", null,
                DateUtil.startOf(day), "Основной", cat);
    }

    private final List<Transaction> txs = List.of(
            tx(TxType.INCOME, "Зарплата", "100000", LocalDate.of(2026, 10, 5)),
            tx(TxType.EXPENSE, "Продукты", "20000", LocalDate.of(2026, 10, 6)),
            tx(TxType.EXPENSE, "Продукты", "5000", LocalDate.of(2026, 11, 2)),
            tx(TxType.EXPENSE, "Транспорт", "7000", LocalDate.of(2026, 11, 3)));

    @Test void sumsByType() {
        assertEquals(new BigDecimal("100000"), Aggregator.sum(txs, TxType.INCOME, Transaction::amountBase));
        assertEquals(new BigDecimal("32000"), Aggregator.sum(txs, TxType.EXPENSE, Transaction::amountBase));
    }

    @Test void groupsExpensesByCategorySortedDescending() {
        Map<String, BigDecimal> m = Aggregator.expensesByCategory(txs, Transaction::amountBase);
        assertEquals(List.of("Продукты", "Транспорт"), List.copyOf(m.keySet()));
        assertEquals(new BigDecimal("25000"), m.get("Продукты"));
    }

    @Test void monthlyIsChronological() {
        var m = Aggregator.monthly(txs, Transaction::amountBase);
        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11)), List.copyOf(m.keySet()));
        assertEquals(new BigDecimal("12000"), m.get(YearMonth.of(2026, 11))[1]);
    }

    @Test void skipsTransactionsWithoutRate() {
        assertEquals(BigDecimal.ZERO, Aggregator.sum(txs, TxType.INCOME, t -> null));
    }
}
