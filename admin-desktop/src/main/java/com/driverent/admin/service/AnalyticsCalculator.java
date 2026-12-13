package com.driverent.admin.service;

import com.driverent.admin.model.Booking;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.model.Vehicle;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure analytics & CSV export helpers for Admin Dashboard and Reports.
 */
public final class AnalyticsCalculator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Kolkata"));

    private AnalyticsCalculator() {}

    public record DashboardKpis(
            double totalRevenue,
            int activeRentals,
            int pendingApprovals,
            double fleetUtilizationPercent,
            int totalActiveVehicles
    ) {}

    public static DashboardKpis computeKpis(List<Vehicle> vehicles, List<Booking> bookings, List<PaymentRecord> payments) {
        double netRevenue = 0.0;
        for (PaymentRecord p : payments) {
            if ("paid".equalsIgnoreCase(p.getStatus()) || "partially_refunded".equalsIgnoreCase(p.getStatus())) {
                netRevenue += Math.max(0, p.getAmount() - p.getRefundedAmount());
            }
        }
        // Include completed/active bookings if payment ledger hasn't been marked paid yet? No, keep netRevenue strictly from paid/partially_refunded payments.
        int activeRentals = 0;
        int pendingApprovals = 0;
        for (Booking b : bookings) {
            if ("active".equalsIgnoreCase(b.getStatus())) activeRentals++;
            else if ("pending".equalsIgnoreCase(b.getStatus())) pendingApprovals++;
        }

        int activeFleet = 0;
        int rentedCount = 0;
        for (Vehicle v : vehicles) {
            if (!v.isArchived() && !"archived".equalsIgnoreCase(v.getStatus())) {
                activeFleet++;
                if ("rented".equalsIgnoreCase(v.getStatus())) rentedCount++;
            }
        }
        double utilization = activeFleet > 0 ? Math.round((rentedCount * 1000.0) / activeFleet) / 10.0 : 0.0;
        return new DashboardKpis(Math.round(netRevenue * 100.0) / 100.0, activeRentals, pendingApprovals, utilization, activeFleet);
    }

    public static Map<String, Double> revenueByCategory(List<Vehicle> vehicles, List<Booking> bookings) {
        Map<String, String> vehicleCat = new LinkedHashMap<>();
        for (Vehicle v : vehicles) {
            vehicleCat.put(v.getId(), v.getCategoryName() != null && !v.getCategoryName().isBlank() ? v.getCategoryName() : "Other");
        }
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Booking b : bookings) {
            if ("cancelled".equalsIgnoreCase(b.getStatus()) || "rejected".equalsIgnoreCase(b.getStatus())) {
                continue;
            }
            String cat = vehicleCat.getOrDefault(b.getVehicleId(), "Other");
            double rentalRev = Math.max(0, b.getSubtotal() - b.getDiscountAmount() + b.getTaxAmount());
            totals.merge(cat, rentalRev, Double::sum);
        }
        return totals;
    }

    public static Map<String, Integer> fleetStatusCounts(List<Vehicle> vehicles) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("Available", 0);
        counts.put("Rented", 0);
        counts.put("Maintenance", 0);
        counts.put("Archived", 0);
        for (Vehicle v : vehicles) {
            if (v.isArchived() || "archived".equalsIgnoreCase(v.getStatus())) {
                counts.merge("Archived", 1, Integer::sum);
            } else if ("rented".equalsIgnoreCase(v.getStatus())) {
                counts.merge("Rented", 1, Integer::sum);
            } else if ("maintenance".equalsIgnoreCase(v.getStatus())) {
                counts.merge("Maintenance", 1, Integer::sum);
            } else {
                counts.merge("Available", 1, Integer::sum);
            }
        }
        return counts;
    }

    public static String bookingsToCsv(List<Booking> bookings) {
        StringBuilder sb = new StringBuilder();
        sb.append("BookingCode,CustomerName,CustomerEmail,Vehicle,PickupDate,ReturnDate,Days,TotalAmount,Status,PaymentStatus\n");
        for (Booking b : bookings) {
            sb.append(csvCell(b.getBookingCode())).append(',')
              .append(csvCell(b.getCustomerName())).append(',')
              .append(csvCell(b.getCustomerEmail())).append(',')
              .append(csvCell(b.getVehicleTitle())).append(',')
              .append(csvCell(b.getPickupDate() != null ? DATE_FMT.format(b.getPickupDate()) : "")).append(',')
              .append(csvCell(b.getReturnDate() != null ? DATE_FMT.format(b.getReturnDate()) : "")).append(',')
              .append(b.getRentalDays()).append(',')
              .append(String.format("%.2f", b.getTotalAmount())).append(',')
              .append(csvCell(b.getStatus())).append(',')
              .append(csvCell(b.getPaymentStatus())).append('\n');
        }
        return sb.toString();
    }

    public static String paymentsToCsv(List<PaymentRecord> payments) {
        StringBuilder sb = new StringBuilder();
        sb.append("PaymentId,BookingCode,Customer,Amount,Deposit,Refunded,Method,Status,DepositStatus,TransactionRef\n");
        for (PaymentRecord p : payments) {
            sb.append(csvCell(p.getId())).append(',')
              .append(csvCell(p.getBookingCode())).append(',')
              .append(csvCell(p.getCustomerName())).append(',')
              .append(String.format("%.2f", p.getAmount())).append(',')
              .append(String.format("%.2f", p.getDepositAmount())).append(',')
              .append(String.format("%.2f", p.getRefundedAmount())).append(',')
              .append(csvCell(p.getMethod())).append(',')
              .append(csvCell(p.getStatus())).append(',')
              .append(csvCell(p.getDepositStatus())).append(',')
              .append(csvCell(p.getTransactionRef())).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}
