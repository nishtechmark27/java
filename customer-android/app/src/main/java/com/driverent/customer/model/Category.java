package com.driverent.customer.model;

import java.io.Serializable;

public class Category implements Serializable {
    private String id;
    private String name;
    private String description;
    private int sortOrder;
    private double depositMultiplier = 1.0;
    private boolean active = true;

    public Category() {}

    public Category(String id, String name, String description, int sortOrder, double depositMultiplier, boolean active) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
        this.depositMultiplier = depositMultiplier;
        this.active = active;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public double getDepositMultiplier() { return depositMultiplier; }
    public void setDepositMultiplier(double depositMultiplier) { this.depositMultiplier = depositMultiplier; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
