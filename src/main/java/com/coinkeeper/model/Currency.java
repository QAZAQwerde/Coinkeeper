package com.coinkeeper.model;

public record Currency(String code, String name, String symbol, int decimals) {
    @Override public String toString() { return code; }
}
