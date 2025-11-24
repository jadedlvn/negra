package com.pawcare.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;

/**
 * Centralizes all currency normalization/formatting logic so both the
 * persistence layer and API responses consistently show two decimal places.
 */
public final class MoneyUtils {

    private static final DecimalFormat TWO_DECIMAL =
            new DecimalFormat("#,##0.00");

    private MoneyUtils() {}

    /**
     * Normalizes any numeric input to a {@link BigDecimal} scaled to two
     * decimal places using HALF_UP rounding. Returns {@code null} when the
     * input itself is {@code null}.
     */
    public static BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Helper for controllers/services that need a human readable string with
     * two decimals (e.g. logging, PDF output).
     */
    public static String format(BigDecimal value) {
        return TWO_DECIMAL.format(value == null ? BigDecimal.ZERO : normalize(value));
    }
}

