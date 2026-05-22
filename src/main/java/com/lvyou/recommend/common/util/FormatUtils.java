package com.lvyou.recommend.common.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class FormatUtils {

    private FormatUtils() {
    }

    public static String isoDateTime(LocalDateTime value) {
        return value == null ? null : value.toString();
    }

    public static String isoDate(LocalDate value) {
        return value == null ? null : value.toString();
    }

    public static double decimalToDouble(BigDecimal value) {
        return value == null ? 0D : value.doubleValue();
    }
}
