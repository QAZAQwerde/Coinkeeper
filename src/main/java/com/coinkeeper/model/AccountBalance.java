package com.coinkeeper.model;

import java.math.BigDecimal;

public record AccountBalance(Account account, BigDecimal balance) { }
