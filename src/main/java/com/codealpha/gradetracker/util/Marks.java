package com.codealpha.gradetracker.util;

import java.math.BigDecimal;

/** Conversion between user-facing decimals and the hundredths stored in the database. */
public final class Marks {
    private Marks() { }

    /** "87.5" becomes 8750. Rejects negatives, more than 2 decimals and non-numbers. */
    public static int parse(String text) {
        BigDecimal v = new BigDecimal(text.trim()).stripTrailingZeros();
        if (v.signum() < 0 || v.scale() > 2) throw new IllegalArgumentException("Marks must be 0 or more, with at most 2 decimals");
        return v.movePointRight(2).intValueExact();
    }

    /** 8750 becomes "87.50". */
    public static String format(int hundredths) { return BigDecimal.valueOf(hundredths, 2).toPlainString(); }
}
