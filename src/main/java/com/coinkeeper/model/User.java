package com.coinkeeper.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record User(long id, String fullName, String email, String passwordHash,
                   String baseCurrency, String alertThresholds, String dateFormat) {
    /** Пороги уведомлений в процентах, по возрастанию. */
    public List<BigDecimal> thresholds() {
        List<BigDecimal> out = new ArrayList<>();
        for (String s : alertThresholds.split(",")) {
            if (!s.isBlank()) out.add(new BigDecimal(s.trim()));
        }
        Collections.sort(out);
        return out;
    }
}
