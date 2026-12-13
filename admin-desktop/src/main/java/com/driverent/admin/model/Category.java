package com.driverent.admin.model;

import java.time.Instant;

public class Category {
    private String id;
    private String name;
    private String description;
    private String iconName;
    private int sortOrder;
    private double depositMultiplier = 1.0;
    private boolean active = true;
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getIconName() { return iconName; }
    public void setIconName(String iconName) { this.iconName = iconName; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public double getDepositMultiplier() { return depositMultiplier; }
    public void setDepositMultiplier(double depositMultiplier) { this.depositMultiplier = depositMultiplier; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return name != null ? name : id;
    }
}
