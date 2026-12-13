package com.driverent.admin.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SystemSettings {
    // pricing
    private double taxRate = 0.18;
    private double defaultDepositRate = 0.25;
    private double weeklyDiscountPercent = 10.0;
    private String currency = "INR";

    // bookingPolicy
    private boolean autoConfirmBookings = false;
    private int freeCancellationHours = 24;
    private double lateCancellationFeePercent = 20.0;
    private int minRentalHours = 24;
    private int maxRentalDays = 60;
    private boolean requireLicenseVerification = false;

    // company & regional defaults (Sullia, Dakshina Kannada, Karnataka, India)
    private String companyName = "DriveRent India";
    private String supportEmail = "support@driverent.in";
    private String supportPhone = "+91 8257 230199";
    private String defaultCity = "Sullia";
    private String defaultDistrict = "Dakshina Kannada";
    private String defaultState = "Karnataka";
    private String defaultCountry = "India";
    private String defaultPinCode = "574239";
    private String countryCode = "+91";
    private String timezone = "Asia/Kolkata";
    private String dateFormat = "DD/MM/YYYY";
    private String locale = "en-IN";
    private List<String> pickupLocations = new ArrayList<>(Arrays.asList(
            "Sullia Town Hub (KVG Circle), Karnataka 574239",
            "Puttur Bus Stand Hub, Dakshina Kannada",
            "Kukke Subrahmanya Road Hub, Dakshina Kannada",
            "Mangaluru International Airport (IXE), Karnataka",
            "Bengaluru Koramangala Hub, Karnataka"
    ));
    private String termsVersion = "2026.1-IN";

    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
    public double getDefaultDepositRate() { return defaultDepositRate; }
    public void setDefaultDepositRate(double defaultDepositRate) { this.defaultDepositRate = defaultDepositRate; }
    public double getWeeklyDiscountPercent() { return weeklyDiscountPercent; }
    public void setWeeklyDiscountPercent(double weeklyDiscountPercent) { this.weeklyDiscountPercent = weeklyDiscountPercent; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public boolean isAutoConfirmBookings() { return autoConfirmBookings; }
    public void setAutoConfirmBookings(boolean autoConfirmBookings) { this.autoConfirmBookings = autoConfirmBookings; }
    public int getFreeCancellationHours() { return freeCancellationHours; }
    public void setFreeCancellationHours(int freeCancellationHours) { this.freeCancellationHours = freeCancellationHours; }
    public double getLateCancellationFeePercent() { return lateCancellationFeePercent; }
    public void setLateCancellationFeePercent(double lateCancellationFeePercent) { this.lateCancellationFeePercent = lateCancellationFeePercent; }
    public int getMinRentalHours() { return minRentalHours; }
    public void setMinRentalHours(int minRentalHours) { this.minRentalHours = minRentalHours; }
    public int getMaxRentalDays() { return maxRentalDays; }
    public void setMaxRentalDays(int maxRentalDays) { this.maxRentalDays = maxRentalDays; }
    public boolean isRequireLicenseVerification() { return requireLicenseVerification; }
    public void setRequireLicenseVerification(boolean requireLicenseVerification) { this.requireLicenseVerification = requireLicenseVerification; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getSupportEmail() { return supportEmail; }
    public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
    public String getSupportPhone() { return supportPhone; }
    public void setSupportPhone(String supportPhone) { this.supportPhone = supportPhone; }
    public String getDefaultCity() { return defaultCity; }
    public void setDefaultCity(String defaultCity) { this.defaultCity = defaultCity; }
    public String getDefaultDistrict() { return defaultDistrict; }
    public void setDefaultDistrict(String defaultDistrict) { this.defaultDistrict = defaultDistrict; }
    public String getDefaultState() { return defaultState; }
    public void setDefaultState(String defaultState) { this.defaultState = defaultState; }
    public String getDefaultCountry() { return defaultCountry; }
    public void setDefaultCountry(String defaultCountry) { this.defaultCountry = defaultCountry; }
    public String getDefaultPinCode() { return defaultPinCode; }
    public void setDefaultPinCode(String defaultPinCode) { this.defaultPinCode = defaultPinCode; }
    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }
    public String getLocale() { return locale; }
    public void setLocale(String locale) { this.locale = locale; }
    public List<String> getPickupLocations() { return pickupLocations; }
    public void setPickupLocations(List<String> pickupLocations) { this.pickupLocations = pickupLocations != null ? pickupLocations : new ArrayList<>(); }
    public String getTermsVersion() { return termsVersion; }
    public void setTermsVersion(String termsVersion) { this.termsVersion = termsVersion; }
}
