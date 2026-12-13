package com.driverent.admin;

import com.driverent.admin.model.Booking;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.AnalyticsCalculator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsCalculatorTest {

    @Test
    void computesKpisCategoryRevenueAndCsvAccurately() {
        Vehicle v1 = new Vehicle();
        v1.setId("v1");
        v1.setCategoryName("Electric");
        v1.setStatus("rented");

        Vehicle v2 = new Vehicle();
        v2.setId("v2");
        v2.setCategoryName("Sedan");
        v2.setStatus("available");

        Vehicle v3 = new Vehicle();
        v3.setId("v3");
        v3.setCategoryName("SUV");
        v3.setArchived(true);
        v3.setStatus("archived");

        Booking b1 = new Booking();
        b1.setBookingCode("DR-2026-1");
        b1.setCustomerName("Alex \"AJ\"");
        b1.setVehicleId("v1");
        b1.setVehicleTitle("Tesla Model 3");
        b1.setSubtotal(300);
        b1.setTaxAmount(30);
        b1.setTotalAmount(630);
        b1.setStatus("active");
        b1.setPickupDate(Instant.parse("2026-07-01T10:00:00Z"));
        b1.setReturnDate(Instant.parse("2026-07-04T10:00:00Z"));

        Booking b2 = new Booking();
        b2.setBookingCode("DR-2026-2");
        b2.setVehicleId("v2");
        b2.setSubtotal(200);
        b2.setTaxAmount(20);
        b2.setStatus("pending");

        PaymentRecord p1 = new PaymentRecord();
        p1.setStatus("partially_refunded");
        p1.setAmount(330);
        p1.setRefundedAmount(50);

        PaymentRecord p2 = new PaymentRecord();
        p2.setStatus("authorized");
        p2.setAmount(220);

        AnalyticsCalculator.DashboardKpis kpis = AnalyticsCalculator.computeKpis(
                List.of(v1, v2, v3), List.of(b1, b2), List.of(p1, p2));

        assertEquals(280.0, kpis.totalRevenue(), 0.01);
        assertEquals(1, kpis.activeRentals());
        assertEquals(1, kpis.pendingApprovals());
        assertEquals(2, kpis.totalActiveVehicles());
        assertEquals(50.0, kpis.fleetUtilizationPercent(), 0.01);

        Map<String, Double> catRev = AnalyticsCalculator.revenueByCategory(List.of(v1, v2, v3), List.of(b1, b2));
        assertEquals(330.0, catRev.get("Electric"), 0.01);
        assertEquals(220.0, catRev.get("Sedan"), 0.01);

        String csv = AnalyticsCalculator.bookingsToCsv(List.of(b1));
        assertTrue(csv.contains("\"Alex \"\"AJ\"\"\""));
        assertTrue(csv.contains("DR-2026-1"));
    }
}
