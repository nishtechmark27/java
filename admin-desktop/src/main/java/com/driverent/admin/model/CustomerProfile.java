package com.driverent.admin.model;

import java.time.Instant;

public class CustomerProfile {
    private String uid;
    private String email;
    private String fullName;
    private String phone;
    private String address;
    private String city = "Sullia";
    private String district = "Dakshina Kannada";
    private String state = "Karnataka";
    private String pinCode = "574239";
    private String preferredCurrency = "INR";
    private String timezone = "Asia/Kolkata";
    private String locale = "en-IN";
    private String driverLicenseNumber;
    private String driverLicenseExpiry;
    private boolean licenseVerified;
    private String accountStatus = "active";
    private String avatarUrl;
    private int totalBookings;
    private double totalSpent;
    private Instant createdAt;
    private Instant updatedAt;

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }
    public String getPreferredCurrency() { return preferredCurrency; }
    public void setPreferredCurrency(String preferredCurrency) { this.preferredCurrency = preferredCurrency; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getLocale() { return locale; }
    public void setLocale(String locale) { this.locale = locale; }
    public String getDriverLicenseNumber() { return driverLicenseNumber; }
    public void setDriverLicenseNumber(String driverLicenseNumber) { this.driverLicenseNumber = driverLicenseNumber; }
    public String getDriverLicenseExpiry() { return driverLicenseExpiry; }
    public void setDriverLicenseExpiry(String driverLicenseExpiry) { this.driverLicenseExpiry = driverLicenseExpiry; }
    public boolean isLicenseVerified() { return licenseVerified; }
    public void setLicenseVerified(boolean licenseVerified) { this.licenseVerified = licenseVerified; }
    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }
    public double getTotalSpent() { return totalSpent; }
    public void setTotalSpent(double totalSpent) { this.totalSpent = totalSpent; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
