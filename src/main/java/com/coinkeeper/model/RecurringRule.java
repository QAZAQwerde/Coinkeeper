package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringRule(long id, long userId, long accountId, long categoryId, String title, TxType type,
                            BigDecimal amount, String currency, Frequency frequency, int interval,
                            LocalDate start, LocalDate end, LocalDate nextRun, LocalDate lastGenerated,
                            boolean active, String accountName, String categoryName) { }
