package com.coinkeeper.dto;

import com.coinkeeper.model.TxType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** id == null — создание, иначе редактирование. Валюта операции = валюта счёта. */
public record TransactionRequest(Long id, long accountId, long categoryId, TxType type,
                                 BigDecimal amount, LocalDate date, String description) { }
