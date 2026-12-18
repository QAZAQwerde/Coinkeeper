package com.coinkeeper.model;

import com.coinkeeper.util.DateUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record Transaction(long id, long userId, long accountId, long categoryId, Long recurringRuleId,
                          LocalDate occurrenceDate, TxType type, BigDecimal amount, String currency,
                          BigDecimal fxRateToBase, BigDecimal amountBase, String baseCurrency,
                          String description, OffsetDateTime date, String accountName, String categoryName) {
    public LocalDate day() { return DateUtil.toLocal(date); }
}
