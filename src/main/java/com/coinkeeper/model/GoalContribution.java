package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record GoalContribution(long id, long goalId, long accountId, String accountName, BigDecimal amountAccount,
                               String accountCurrency, BigDecimal amountGoal, BigDecimal rate, OffsetDateTime date) { }
