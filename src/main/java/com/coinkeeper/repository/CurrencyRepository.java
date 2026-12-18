package com.coinkeeper.repository;

import com.coinkeeper.database.Db;
import com.coinkeeper.model.Currency;

import java.util.List;

public class CurrencyRepository {
    public List<Currency> findAll() {
        return Db.list("SELECT code, name, symbol, decimal_places FROM currencies ORDER BY code",
                rs -> new Currency(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
    }
}
