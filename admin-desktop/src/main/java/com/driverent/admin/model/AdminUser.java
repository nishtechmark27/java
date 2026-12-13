package com.driverent.admin.model;

import java.time.Instant;

public class AdminUser {
    private String uid;
    private String email;
    private String displayName;
    private String role;
    private boolean active;
    private String idToken;
    private String refreshToken;
    private long expiresAtEpochSec;
    private boolean demoMode;

    public boolean isTokenExpired() {
        return !demoMode && Instant.now().getEpochSecond() >= (expiresAtEpochSec - 60);
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getIdToken() { return idToken; }
    public void setIdToken(String idToken) { this.idToken = idToken; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public long getExpiresAtEpochSec() { return expiresAtEpochSec; }
    public void setExpiresAtEpochSec(long expiresAtEpochSec) { this.expiresAtEpochSec = expiresAtEpochSec; }
    public boolean isDemoMode() { return demoMode; }
    public void setDemoMode(boolean demoMode) { this.demoMode = demoMode; }
}
