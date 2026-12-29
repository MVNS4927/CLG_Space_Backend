package com.clgspace.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Server-side money rules. Pure Java so it can be tested without Spring. */
public final class Pricing {
    private Pricing() {}

    /** Dates are inclusive; unitDays is 1, 7 or 30; partial units round up. */
    public static BigDecimal rental(LocalDate start, LocalDate end, int unitDays, BigDecimal unitPrice) {
        if (end.isBefore(start)) throw new IllegalArgumentException("End date is before start date");
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        return unitPrice.multiply(BigDecimal.valueOf(Math.ceilDiv(days, unitDays)));
    }

    public static int sheets(int pages, boolean doubleSided) {
        if (pages < 1) throw new IllegalArgumentException("Page count must be positive");
        return doubleSided ? Math.ceilDiv(pages, 2) : pages;
    }

    public static BigDecimal printing(int pages, boolean doubleSided, BigDecimal rate, BigDecimal binding) {
        return rate.multiply(BigDecimal.valueOf(sheets(pages, doubleSided))).add(binding);
    }
}
