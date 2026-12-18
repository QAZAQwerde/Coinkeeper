package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Transfer(long id, long userId, long fromAccountId, long toAccountId, BigDecimal fromAmount,
                       BigDecimal toAmount, String fromCurrency, String toCurrency, BigDecimal rate,
                       OffsetDateTime date, String description, String fromName, String toName) { }
