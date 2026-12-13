package com.driverent.customer;

import com.driverent.customer.util.IndianFormat;
import org.junit.Test;

import static org.junit.Assert.*;

public class IndianFormatTest {

    @Test
    public void formatsIndianRupeesWithIndianGrouping() {
        assertEquals("₹500", IndianFormat.inr(500));
        assertEquals("₹1,000", IndianFormat.inr(1000));
        assertEquals("₹10,000", IndianFormat.inr(10000));
        assertEquals("₹1,00,000", IndianFormat.inr(100000));
        assertEquals("₹12,34,567.50", IndianFormat.inr(1234567.50));
    }

    @Test
    public void formatsDatesInIstDdMmYyyyAndValidatesPinCodes() {
        // 2026-07-15T18:45:00Z -> 16/07/2026 00:15 IST
        long utcMs = 1784141100000L;
        assertEquals("16/07/2026", IndianFormat.date(utcMs));
        assertEquals("16/07/2026 00:15 IST", IndianFormat.dateTime(utcMs));

        assertTrue(IndianFormat.isValidPinCode("574239"));
        assertFalse(IndianFormat.isValidPinCode("074239"));
        assertFalse(IndianFormat.isValidPinCode("57423"));
    }
}
