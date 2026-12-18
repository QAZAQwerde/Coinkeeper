package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Alert(long id, long userId, Long budgetId, String type, BigDecimal threshold, String message,
                    boolean read, OffsetDateTime createdAt) { }
