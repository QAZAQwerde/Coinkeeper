package com.coinkeeper.model;

import java.math.BigDecimal;

public record BudgetLimit(long id, long budgetId, long categoryId, String categoryName, BigDecimal amount) { }
