package com.driverent.admin;

import com.driverent.admin.ui.UiHelper;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class UiHelperTest {

    @Test
    void formatsIndianRupeesWithIndianGrouping() {
        assertEquals("₹500", UiHelper.formatCurrency(500));
        assertEquals("₹1,000", UiHelper.formatCurrency(1000));
        assertEquals("₹10,000", UiHelper.formatCurrency(10000));
        assertEquals("₹1,00,000", UiHelper.formatCurrency(100000));
        assertEquals("₹12,34,567.50", UiHelper.formatCurrency(1234567.5));
    }

    @Test
    void formatsDatesInIstDdMmYyyy() {
        // 2026-07-15T18:45:00Z -> 2026-07-16 00:15 IST
        Instant utc = Instant.parse("2026-07-15T18:45:00Z");
        assertEquals("16/07/2026", UiHelper.formatDate(utc));
        assertEquals("16/07/2026 00:15 IST", UiHelper.formatDateTime(utc));
    }
}
