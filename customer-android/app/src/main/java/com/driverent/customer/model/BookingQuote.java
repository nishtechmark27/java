package com.driverent.customer.model;

import java.io.Serializable;

public class BookingQuote implements Serializable {
    private int rentalDays;
    private double dailyRate;
    private double subtotal;
    private double discountAmount;
    private double taxRate;
    private double taxAmount;
    private double securityDeposit;
    private double totalAmount;
    private boolean autoConfirmBookings;
    private int freeCancellationHours = 24;
    private double lateCancellationFeePercent = 20.0;

    public BookingQuote() {}

    public int getRentalDays() { return rentalDays; }
    public void setRentalDays(int rentalDays) { this.rentalDays = rentalDays; }
    public double getDailyRate() { return dailyRate; }
    public void setDailyRate(double dailyRate) { this.dailyRate = dailyRate; }
    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
    public double getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(double discountAmount) { this.discountAmount = discountAmount; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
    public double getTaxAmount() { return taxAmount; }
    public void setTaxAmount(double taxAmount) { this.taxAmount = taxAmount; }
    public double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(double securityDeposit) { this.securityDeposit = securityDeposit; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public boolean isAutoConfirmBookings() { return autoConfirmBookings; }
    public void setAutoConfirmBookings(boolean autoConfirmBookings) { this.autoConfirmBookings = autoConfirmBookings; }
    public int getFreeCancellationHours() { return freeCancellationHours; }
    public void setFreeCancellationHours(int freeCancellationHours) { this.freeCancellationHours = freeCancellationHours; }
    public double getLateCancellationFeePercent() { return lateCancellationFeePercent; }
    public void setLateCancellationFeePercent(double lateCancellationFeePercent) { this.lateCancellationFeePercent = lateCancellationFeePercent; }
}
