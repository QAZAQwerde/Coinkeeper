package com.coinkeeper.analytics;

import com.coinkeeper.model.Transaction;
import com.coinkeeper.model.TxType;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Чистые агрегаты над списком транзакций (Java Collections: ArrayList, HashMap, TreeMap).
 * conv возвращает сумму операции в основной валюте или null, если курса нет (операция пропускается).
 */
public final class Aggregator {
    private Aggregator() {}

    public static BigDecimal sum(List<Transaction> txs, TxType type, Function<Transaction, BigDecimal> conv) {
        BigDecimal total = BigDecimal.ZERO;
        for (Transaction t : txs) {
            if (t.type() != type) continue;
            BigDecimal v = conv.apply(t);
            if (v != null) total = total.add(v);
        }
        return total;
    }

    /** Расходы по категориям, по убыванию суммы. */
    public static Map<String, BigDecimal> expensesByCategory(List<Transaction> txs, Function<Transaction, BigDecimal> conv) {
        Map<String, BigDecimal> grouped = new HashMap<>();
        for (Transaction t : txs) {
            if (t.type() != TxType.EXPENSE) continue;
            BigDecimal v = conv.apply(t);
            if (v != null) grouped.merge(t.categoryName(), v, BigDecimal::add);
        }
        List<Map.Entry<String, BigDecimal>> entries = new ArrayList<>(grouped.entrySet());
        entries.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        Map<String, BigDecimal> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, BigDecimal> e : entries) sorted.put(e.getKey(), e.getValue());
        return sorted;
    }

    /** Хронологическая статистика: месяц → [доходы, расходы]. */
    public static TreeMap<YearMonth, BigDecimal[]> monthly(List<Transaction> txs, Function<Transaction, BigDecimal> conv) {
        TreeMap<YearMonth, BigDecimal[]> map = new TreeMap<>();
        for (Transaction t : txs) {
            BigDecimal v = conv.apply(t);
            if (v == null) continue;
            BigDecimal[] cell = map.computeIfAbsent(YearMonth.from(t.day()),
                    k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            int i = t.type() == TxType.INCOME ? 0 : 1;
            cell[i] = cell[i].add(v);
        }
        return map;
    }
}
