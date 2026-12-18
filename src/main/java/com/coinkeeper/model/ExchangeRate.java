package com.coinkeeper.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExchangeRate(long id, String base, String quote, BigDecimal rate, LocalDate date, String source) { }
