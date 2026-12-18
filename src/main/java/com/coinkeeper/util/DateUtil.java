package com.coinkeeper.util;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class DateUtil {
    public static final ZoneId ZONE = ZoneId.systemDefault();

    private DateUtil() {}

    public static OffsetDateTime startOf(LocalDate d) { return d.atStartOfDay(ZONE).toOffsetDateTime(); }

    public static LocalDate toLocal(OffsetDateTime t) { return t.atZoneSameInstant(ZONE).toLocalDate(); }

    public static LocalDate today() { return LocalDate.now(ZONE); }
}
