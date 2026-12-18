package com.coinkeeper.model;

import java.math.BigDecimal;

public record Account(long id, long userId, String name, AccountType type, String currency,
                      BigDecimal initialBalance, boolean active) {
    @Override public String toString() { return name + " (" + currency + ")"; }
}
