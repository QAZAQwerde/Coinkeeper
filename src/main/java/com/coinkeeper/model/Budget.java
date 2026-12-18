package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Budget(long id, long userId, String name, BigDecimal amount, String currency,
                     LocalDate start, LocalDate end) { }
