package com.driverent.customer.model;

import java.util.Arrays;
import java.util.List;

public class BookingPolicy {
    private double taxRate = 0.18;
    private double weeklyDiscountPercent = 10.0;
    private String currency = "INR";
    private String timezone = "Asia/Kolkata";
    private boolean autoConfirmBookings = false;
    private int freeCancellationHours = 24;
    private double lateCancellationFeePercent = 20.0;
    private int maxRentalDays = 60;
    private List<String> pickupLocations = Arrays.asList(
            "Sullia Town Hub (KVG Circle), Karnataka 574239",
            "Puttur Bus Stand Hub, Dakshina Kannada",
            "Kukke Subrahmanya Road Hub, Dakshina Kannada",
            "Mangaluru International Airport (IXE), Karnataka",
            "Bengaluru Koramangala Hub, Karnataka"
    );

    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
    public double getWeeklyDiscountPercent() { return weeklyDiscountPercent; }
    public void setWeeklyDiscountPercent(double weeklyDiscountPercent) { this.weeklyDiscountPercent = weeklyDiscountPercent; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public boolean isAutoConfirmBookings() { return autoConfirmBookings; }
    public void setAutoConfirmBookings(boolean autoConfirmBookings) { this.autoConfirmBookings = autoConfirmBookings; }
    public int getFreeCancellationHours() { return freeCancellationHours; }
    public void setFreeCancellationHours(int freeCancellationHours) { this.freeCancellationHours = freeCancellationHours; }
    public double getLateCancellationFeePercent() { return lateCancellationFeePercent; }
    public void setLateCancellationFeePercent(double lateCancellationFeePercent) { this.lateCancellationFeePercent = lateCancellationFeePercent; }
    public int getMaxRentalDays() { return maxRentalDays; }
    public void setMaxRentalDays(int maxRentalDays) { this.maxRentalDays = maxRentalDays; }
    public List<String> getPickupLocations() { return pickupLocations; }
    public void setPickupLocations(List<String> pickupLocations) {
        if (pickupLocations != null && !pickupLocations.isEmpty()) this.pickupLocations = pickupLocations;
    }
}
