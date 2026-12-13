package com.driverent.customer;

import com.driverent.customer.model.BookedSlot;
import com.driverent.customer.model.BookingPolicy;
import com.driverent.customer.model.BookingQuote;
import com.driverent.customer.util.PricingCalculator;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class PricingCalculatorTest {
    private static final long DAY = PricingCalculator.MS_PER_DAY;
    private static final long HOUR = PricingCalculator.MS_PER_HOUR;

    @Test
    public void calculatesDaysAndWeeklyDiscountAccurately() {
        BookingPolicy policy = new BookingPolicy();
        policy.setTaxRate(0.10);
        policy.setWeeklyDiscountPercent(10.0);

        long start = 1_780_000_000_000L;
        BookingQuote q3 = PricingCalculator.calculateQuote(100.0, 300.0, start, start + 3 * DAY, policy, 1.0);
        assertEquals(3, q3.getRentalDays());
        assertEquals(300.0, q3.getSubtotal(), 0.01);
        assertEquals(0.0, q3.getDiscountAmount(), 0.01);
        assertEquals(30.0, q3.getTaxAmount(), 0.01);
        assertEquals(630.0, q3.getTotalAmount(), 0.01);

        BookingQuote q7 = PricingCalculator.calculateQuote(100.0, 300.0, start, start + 7 * DAY, policy, 1.5);
        assertEquals(7, q7.getRentalDays());
        assertEquals(700.0, q7.getSubtotal(), 0.01);
        assertEquals(70.0, q7.getDiscountAmount(), 0.01);
        assertEquals(63.0, q7.getTaxAmount(), 0.01);
        assertEquals(450.0, q7.getSecurityDeposit(), 0.01);
        assertEquals(1143.0, q7.getTotalAmount(), 0.01);
    }

    @Test
    public void detectsOverlappingBookedSlotsExcludingCancelled() {
        long start = 1_780_000_000_000L;
        List<BookedSlot> slots = List.of(
                new BookedSlot("b1", start + 2 * DAY, start + 5 * DAY, "confirmed"),
                new BookedSlot("b2", start + 6 * DAY, start + 8 * DAY, "cancelled")
        );

        assertTrue(PricingCalculator.hasConflict(start + 3 * DAY, start + 4 * DAY, slots));
        assertFalse(PricingCalculator.hasConflict(start, start + 2 * DAY, slots));
        assertFalse(PricingCalculator.hasConflict(start + 6 * DAY, start + 8 * DAY, slots));
    }

    @Test
    public void computesCancellationFeeInsideAndOutsideFreeWindow() {
        long pickup = 1_780_000_000_000L;
        double free = PricingCalculator.calculateCancellationFee(pickup - 30 * HOUR, pickup, 400.0, 0.0, 24, 20.0);
        assertEquals(0.0, free, 0.01);

        double late = PricingCalculator.calculateCancellationFee(pickup - 5 * HOUR, pickup, 400.0, 40.0, 24, 20.0);
        assertEquals(72.0, late, 0.01);
    }
}
