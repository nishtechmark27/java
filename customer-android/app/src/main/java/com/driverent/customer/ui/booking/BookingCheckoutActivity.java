package com.driverent.customer.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.BookingPolicy;
import com.driverent.customer.model.BookingQuote;
import com.driverent.customer.model.Vehicle;
import com.driverent.customer.util.IndianFormat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.Locale;

public class BookingCheckoutActivity extends AppCompatActivity {
    private final DriveRentRepository repo = DriveRentRepository.get();

    private Vehicle vehicle;
    private long pickupMs, returnMs;
    private BookingQuote quote;

    private Spinner spPickup, spReturn;
    private RadioGroup rgPayment;
    private TextInputEditText etNotes;
    private ProgressBar progressBar;
    private TextView tvError;
    private MaterialButton btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_checkout);

        vehicle = (Vehicle) getIntent().getSerializableExtra("vehicle");
        pickupMs = getIntent().getLongExtra("pickupMs", 0);
        returnMs = getIntent().getLongExtra("returnMs", 0);
        quote = (BookingQuote) getIntent().getSerializableExtra("quote");
        if (vehicle == null || quote == null) {
            finish();
            return;
        }

        findViewById(R.id.btnBackCheckout).setOnClickListener(v -> finish());
        spPickup = findViewById(R.id.spPickupHub);
        spReturn = findViewById(R.id.spReturnHub);
        rgPayment = findViewById(R.id.rgPaymentMethod);
        etNotes = findViewById(R.id.etNotes);
        progressBar = findViewById(R.id.progressCheckout);
        tvError = findViewById(R.id.tvCheckoutError);
        btnSubmit = findViewById(R.id.btnSubmitBooking);

        ((TextView) findViewById(R.id.tvCheckoutVehicle)).setText(vehicle.getTitle());
        ((TextView) findViewById(R.id.tvCheckoutDates)).setText(
                IndianFormat.dateTime(pickupMs) + "  →  " + IndianFormat.dateTime(returnMs));

        StringBuilder bd = new StringBuilder();
        bd.append(String.format(Locale.US, "Rental (%d days × %s): %s\n",
                quote.getRentalDays(), IndianFormat.inr(quote.getDailyRate()), IndianFormat.inr(quote.getSubtotal())));
        if (quote.getDiscountAmount() > 0) {
            bd.append("Weekly Discount: -" + IndianFormat.inr(quote.getDiscountAmount()) + "\n");
        }
        bd.append(String.format(Locale.US, "GST (%.0f%%): %s\n", quote.getTaxRate() * 100, IndianFormat.inr(quote.getTaxAmount())));
        bd.append("Refundable Security Deposit: " + IndianFormat.inr(quote.getSecurityDeposit()) + "\n");
        bd.append("Total Due: " + IndianFormat.inr(quote.getTotalAmount()));
        ((TextView) findViewById(R.id.tvBreakdown)).setText(bd.toString());

        ((TextView) findViewById(R.id.tvPolicySummary)).setText(String.format(Locale.US,
                "Policy: Free cancellation up to %d hours before pickup (%.0f%% fee thereafter). %s",
                quote.getFreeCancellationHours(),
                quote.getLateCancellationFeePercent(),
                quote.isAutoConfirmBookings() ? "Instant confirmation enabled." : "Admin review required after submission."));

        repo.fetchBookingPolicy(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(BookingPolicy policy) {
                runOnUiThread(() -> bindHubs(policy.getPickupLocations()));
            }
            @Override
            public void onError(String message) {
                runOnUiThread(() -> bindHubs(List.of(vehicle.getLocation())));
            }
        });

        btnSubmit.setOnClickListener(v -> submitBooking());
    }

    private void bindHubs(List<String> hubs) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, hubs);
        spPickup.setAdapter(adapter);
        spReturn.setAdapter(adapter);
        for (int i = 0; i < hubs.size(); i++) {
            if (hubs.get(i).equalsIgnoreCase(vehicle.getLocation())) {
                spPickup.setSelection(i);
                spReturn.setSelection(i);
                break;
            }
        }
    }

    private void submitBooking() {
        String pickupLoc = spPickup.getSelectedItem() != null ? spPickup.getSelectedItem().toString() : vehicle.getLocation();
        String returnLoc = spReturn.getSelectedItem() != null ? spReturn.getSelectedItem().toString() : pickupLoc;
        int checkedId = rgPayment.getCheckedRadioButtonId();
        String method = checkedId == R.id.rbBank ? "bank_transfer"
                : checkedId == R.id.rbCash ? "cash_at_pickup" : "card";
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        btnSubmit.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        repo.createBooking(vehicle, pickupMs, returnMs, pickupLoc, returnLoc, method, notes, quote,
                new DriveRentRepository.Callback<>() {
                    @Override
                    public void onSuccess(String bookingId) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(BookingCheckoutActivity.this, "Booking submitted!", Toast.LENGTH_LONG).show();
                            Intent detail = new Intent(BookingCheckoutActivity.this, BookingDetailActivity.class);
                            detail.putExtra("bookingId", bookingId);
                            startActivity(detail);
                            finish();
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            btnSubmit.setEnabled(true);
                            tvError.setText(message);
                            tvError.setVisibility(View.VISIBLE);
                        });
                    }
                });
    }
}
