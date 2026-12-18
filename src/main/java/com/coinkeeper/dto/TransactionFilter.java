package com.coinkeeper.dto;

import com.coinkeeper.model.TxType;

import java.time.LocalDate;

public record TransactionFilter(String text, LocalDate from, LocalDate to, TxType type,
                                Long accountId, Long categoryId, Sort sort) {
    public enum Sort { DATE_DESC, DATE_ASC, AMOUNT_DESC, AMOUNT_ASC }

    public static TransactionFilter all() {
        return new TransactionFilter(null, null, null, null, null, null, Sort.DATE_DESC);
    }
}
