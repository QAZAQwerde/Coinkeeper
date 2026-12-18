package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FinancialGoal(long id, long userId, String title, String description, BigDecimal target,
                            String currency, LocalDate start, LocalDate targetDate, GoalStatus status) { }
