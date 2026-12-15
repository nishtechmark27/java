package com.driverent.customer.util;

import com.driverent.customer.model.BookedSlot;
import com.driverent.customer.model.BookingPolicy;
import com.driverent.customer.model.BookingQuote;

import java.util.List;

/**
 * Pure domain math mirroring Supabase pricing logic (`supabase/tests/pricing.js` & SQL RPC `calculate_booking_quote`)
 * for instant UI quote previews, overlap checking, and cancellation policy estimation.
 * Authoritative booking creation & pricing remain server-side in Supabase Postgres RPCs.
 */
public final class PricingCalculator {
    public static final long MS_PER_HOUR = 60L * 60L * 1000L;
    public static final long MS_PER_DAY = 24L * MS_PER_HOUR;

    private PricingCalculator() {}

    public static double roundCurrency(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static int calculateRentalDays(long pickupMs, long returnMs) {
        if (returnMs <= pickupMs) {
            throw new IllegalArgumentException("Return date must be after pickup date.");
        }
        long diffMs = returnMs - pickupMs;
        int wholeDays = (int) (diffMs / MS_PER_DAY);
        double remainderHours = (double) (diffMs - wholeDays * MS_PER_DAY) / MS_PER_HOUR;
        if (wholeDays == 0) return 1;
        return remainderHours > 2.0 ? wholeDays + 1 : wholeDays;
    }

    public static BookingQuote calculateQuote(
            double dailyRate,
            double vehicleSecurityDeposit,
            long pickupMs,
            long returnMs,
            BookingPolicy policy,
            double depositMultiplier
    ) {
        if (dailyRate <= 0) {
            throw new IllegalArgumentException("Daily rate must be positive.");
        }
        int days = calculateRentalDays(pickupMs, returnMs);
        if (days > policy.getMaxRentalDays()) {
            throw new IllegalArgumentException("Maximum rental duration is " + policy.getMaxRentalDays() + " days.");
        }

        double subtotal = roundCurrency(dailyRate * days);
        double discountRate = days >= 7 ? Math.max(0.0, policy.getWeeklyDiscountPercent()) / 100.0 : 0.0;
        double discountAmount = roundCurrency(subtotal * discountRate);
        double taxable = roundCurrency(subtotal - discountAmount);
        double taxAmount = roundCurrency(taxable * Math.max(0.0, policy.getTaxRate()));
        double deposit = roundCurrency(vehicleSecurityDeposit * Math.max(0.5, depositMultiplier));
        double total = roundCurrency(taxable + taxAmount + deposit);

        BookingQuote q = new BookingQuote();
        q.setRentalDays(days);
        q.setDailyRate(roundCurrency(dailyRate));
        q.setSubtotal(subtotal);
        q.setDiscountAmount(discountAmount);
        q.setTaxRate(policy.getTaxRate());
        q.setTaxAmount(taxAmount);
        q.setSecurityDeposit(deposit);
        q.setTotalAmount(total);
        q.setAutoConfirmBookings(policy.isAutoConfirmBookings());
        q.setFreeCancellationHours(policy.getFreeCancellationHours());
        q.setLateCancellationFeePercent(policy.getLateCancellationFeePercent());
        return q;
    }

    public static boolean datesOverlap(long startA, long endA, long startB, long endB) {
        return startA < endB && endA > startB;
    }

    public static boolean hasConflict(long pickupMs, long returnMs, List<BookedSlot> slots) {
        if (slots == null) return false;
        for (BookedSlot slot : slots) {
            String st = slot.getStatus();
            if ("pending".equalsIgnoreCase(st) || "confirmed".equalsIgnoreCase(st) || "active".equalsIgnoreCase(st)) {
                if (datesOverlap(pickupMs, returnMs, slot.getPickupDateMs(), slot.getReturnDateMs())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static double calculateCancellationFee(
            long nowMs,
            long pickupMs,
            double subtotal,
            double discountAmount,
            int freeCancellationHours,
            double lateCancellationFeePercent
    ) {
        double hoursUntil = (double) (pickupMs - nowMs) / MS_PER_HOUR;
        if (hoursUntil >= freeCancellationHours) {
            return 0.0;
        }
        double netRental = Math.max(0.0, subtotal - discountAmount);
        return roundCurrency(netRental * (Math.max(0.0, lateCancellationFeePercent) / 100.0));
    }
}
