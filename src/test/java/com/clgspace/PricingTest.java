package com.clgspace;

import static org.junit.jupiter.api.Assertions.*;

import com.clgspace.util.Pricing;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PricingTest {
    @Test void printingRoundsOddPagesUp() {
        assertEquals(6, Pricing.sheets(11, true));
        assertEquals(5, Pricing.sheets(10, true));
        assertEquals(11, Pricing.sheets(11, false));
        assertEquals(new BigDecimal("42.00"), Pricing.printing(11, true, new BigDecimal("2.00"), new BigDecimal("30.00")));
    }
    @Test void rentalDatesAreInclusiveAndRoundUp() {
        var d = LocalDate.of(2026, 1, 1);
        assertEquals(new BigDecimal("100"), Pricing.rental(d, d, 1, new BigDecimal("100")));
        assertEquals(new BigDecimal("100"), Pricing.rental(d, d.plusDays(6), 7, new BigDecimal("100")));
        assertEquals(new BigDecimal("200"), Pricing.rental(d, d.plusDays(7), 7, new BigDecimal("100")));
    }
}
