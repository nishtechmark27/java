package com.driverent.customer.model;

import java.io.Serializable;

public class BookedSlot implements Serializable {
    private String bookingId;
    private long pickupDateMs;
    private long returnDateMs;
    private String status;

    public BookedSlot() {}

    public BookedSlot(String bookingId, long pickupDateMs, long returnDateMs, String status) {
        this.bookingId = bookingId;
        this.pickupDateMs = pickupDateMs;
        this.returnDateMs = returnDateMs;
        this.status = status;
    }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public long getPickupDateMs() { return pickupDateMs; }
    public void setPickupDateMs(long pickupDateMs) { this.pickupDateMs = pickupDateMs; }
    public long getReturnDateMs() { return returnDateMs; }
    public void setReturnDateMs(long returnDateMs) { this.returnDateMs = returnDateMs; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
