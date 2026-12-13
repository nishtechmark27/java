package com.driverent.customer.ui.booking;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.Booking;
import com.driverent.customer.model.BookingPolicy;
import com.driverent.customer.util.IndianFormat;
import com.driverent.customer.util.PricingCalculator;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class BookingDetailActivity extends AppCompatActivity {
    private final DriveRentRepository repo = DriveRentRepository.get();

    private String bookingId;
    private Booking booking;
    private BookingPolicy policy = new BookingPolicy();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_detail);

        findViewById(R.id.btnBackBooking).setOnClickListener(v -> finish());
        bookingId = getIntent().getStringExtra("bookingId");
        if (bookingId == null || bookingId.isEmpty()) {
            finish();
            return;
        }

        repo.fetchBookingPolicy(new DriveRentRepository.Callback<>() {
            @Override public void onSuccess(BookingPolicy p) { policy = p; }
            @Override public void onError(String message) {}
        });

        loadBooking();
    }

    private void loadBooking() {
        repo.fetchBookingById(bookingId, new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(Booking b) {
                runOnUiThread(() -> {
                    booking = b;
                    bindBooking(b);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(BookingDetailActivity.this, message, Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        });
    }

    private void bindBooking(Booking b) {
        ((TextView) findViewById(R.id.tvDetailCode)).setText("Reservation " + b.getBookingCode());
        ((TextView) findViewById(R.id.tvDetailVehicle)).setText(b.getVehicleTitle());
        String st = b.getStatus() != null ? b.getStatus().toUpperCase(Locale.US) : "PENDING";
        ((TextView) findViewById(R.id.tvDetailStatus)).setText(st);

        String stepper = switch (st) {
            case "PENDING" -> "● Submitted   ○ Confirmed   ○ Active   ○ Completed";
            case "CONFIRMED" -> "✓ Submitted   ● Confirmed   ○ Active   ○ Completed";
            case "ACTIVE" -> "✓ Submitted   ✓ Confirmed   ● Active   ○ Completed";
            case "COMPLETED" -> "✓ Submitted   ✓ Confirmed   ✓ Active   ● Completed";
            default -> "Status: " + st;
        };
        ((TextView) findViewById(R.id.tvDetailStepper)).setText(stepper);

        String trip = String.format(Locale.US,
                "Pickup: %s\n%s\n\nReturn: %s\n%s\n\n" +
                "Rental (%d days × %s): %s\nDiscount: -%s\nGST: %s\nSecurity Deposit: %s\n" +
                "Total: %s\nPayment Status: %s",
                b.getPickupLocation(), IndianFormat.dateTime(b.getPickupDateMs()),
                b.getReturnLocation(), IndianFormat.dateTime(b.getReturnDateMs()),
                b.getRentalDays(), IndianFormat.inr(b.getDailyRate()), IndianFormat.inr(b.getSubtotal()),
                IndianFormat.inr(b.getDiscountAmount()), IndianFormat.inr(b.getTaxAmount()), IndianFormat.inr(b.getSecurityDeposit()),
                IndianFormat.inr(b.getTotalAmount()),
                b.getPaymentStatus() != null ? b.getPaymentStatus().replace('_', ' ').toUpperCase(Locale.US) : "PENDING");
        ((TextView) findViewById(R.id.tvDetailTrip)).setText(trip);

        TextView tvReason = findViewById(R.id.tvReasonNote);
        if (b.getRejectionReason() != null && !b.getRejectionReason().isEmpty()) {
            tvReason.setText("Rejection reason: " + b.getRejectionReason());
            tvReason.setVisibility(View.VISIBLE);
        } else if (b.getCancellationReason() != null && !b.getCancellationReason().isEmpty()) {
            tvReason.setText("Cancelled: " + b.getCancellationReason() + " (Fee: " + IndianFormat.inr(b.getCancellationFee()) + ")");
            tvReason.setVisibility(View.VISIBLE);
        } else {
            tvReason.setVisibility(View.GONE);
        }

        MaterialButton btnCancel = findViewById(R.id.btnCancelBooking);
        boolean cancellable = "PENDING".equals(st) || "CONFIRMED".equals(st);
        btnCancel.setVisibility(cancellable ? View.VISIBLE : View.GONE);
        btnCancel.setOnClickListener(v -> confirmCancellation());
    }

    private void confirmCancellation() {
        double fee = PricingCalculator.calculateCancellationFee(
                System.currentTimeMillis(), booking.getPickupDateMs(),
                booking.getSubtotal(), booking.getDiscountAmount(),
                policy.getFreeCancellationHours(), policy.getLateCancellationFeePercent());

        String msg = fee == 0
                ? "You are within the free cancellation window (" + policy.getFreeCancellationHours() + "h before pickup). No cancellation fee will apply."
                : String.format(Locale.US, "You are within %d hours of pickup. A late cancellation fee of %s will apply.",
                        policy.getFreeCancellationHours(), IndianFormat.inr(fee));

        new AlertDialog.Builder(this)
                .setTitle("Cancel Reservation?")
                .setMessage(msg)
                .setPositiveButton("Confirm Cancel", (d, w) -> {
                    repo.cancelBooking(booking.getId(), "Cancelled by customer in app", new DriveRentRepository.Callback<>() {
                        @Override
                        public void onSuccess(Void result) {
                            runOnUiThread(() -> {
                                Toast.makeText(BookingDetailActivity.this, "Booking cancelled", Toast.LENGTH_SHORT).show();
                                loadBooking();
                            });
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> Toast.makeText(BookingDetailActivity.this, message, Toast.LENGTH_LONG).show());
                        }
                    });
                })
                .setNegativeButton("Keep Booking", null)
                .show();
    }
}
