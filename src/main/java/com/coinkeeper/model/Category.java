package com.coinkeeper.model;

public record Category(long id, long userId, String name, TxType type, String color, String icon, boolean isDefault) {
    @Override public String toString() { return name; }
}
