package com.driverent.customer.ui.vehicle;

import android.content.Intent;
import android.os.Bundle;
import android.os.Parcel;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.BookedSlot;
import com.driverent.customer.model.BookingQuote;
import com.driverent.customer.model.Vehicle;
import com.driverent.customer.ui.booking.BookingCheckoutActivity;
import com.driverent.customer.util.IndianFormat;
import com.driverent.customer.util.PricingCalculator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class VehicleDetailActivity extends AppCompatActivity {
    private final DriveRentRepository repo = DriveRentRepository.get();

    private Vehicle vehicle;
    private double depositMultiplier = 1.0;
    private List<BookedSlot> bookedSlots = new ArrayList<>();
    private long selectedPickupMs = 0;
    private long selectedReturnMs = 0;
    private BookingQuote currentQuote;

    private TextView tvBookedWindows, tvSelectedDates, tvQuoteSummary;
    private MaterialButton btnContinue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vehicle_detail);

        vehicle = (Vehicle) getIntent().getSerializableExtra("vehicle");
        depositMultiplier = getIntent().getDoubleExtra("depositMultiplier", 1.0);
        if (vehicle == null) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvBookedWindows = findViewById(R.id.tvBookedWindows);
        tvSelectedDates = findViewById(R.id.tvSelectedDates);
        tvQuoteSummary = findViewById(R.id.tvQuoteSummary);
        btnContinue = findViewById(R.id.btnContinueBooking);

        bindVehicleInfo();
        loadBookedSlots();

        findViewById(R.id.btnPickDates).setOnClickListener(v -> openDatePicker());
        btnContinue.setOnClickListener(v -> {
            if (currentQuote == null) return;
            Intent intent = new Intent(this, BookingCheckoutActivity.class);
            intent.putExtra("vehicle", vehicle);
            intent.putExtra("pickupMs", selectedPickupMs);
            intent.putExtra("returnMs", selectedReturnMs);
            intent.putExtra("quote", currentQuote);
            startActivity(intent);
        });
    }

    private void bindVehicleInfo() {
        ((TextView) findViewById(R.id.tvCategory)).setText(
                vehicle.getCategoryName() != null ? vehicle.getCategoryName().toUpperCase(Locale.US) : "FLEET");
        ((TextView) findViewById(R.id.tvRating)).setText(
                String.format(Locale.US, "★ %.1f (%d)", vehicle.getRating(), vehicle.getReviewCount()));
        ((TextView) findViewById(R.id.tvVehicleTitle)).setText(vehicle.getTitle());
        ((TextView) findViewById(R.id.tvRateInfo)).setText(
                IndianFormat.inr(vehicle.getDailyRate()) + " / day  •  Deposit " + IndianFormat.inr(vehicle.getSecurityDeposit()));
        ((TextView) findViewById(R.id.tvDescription)).setText(vehicle.getDescription());

        ((TextView) findViewById(R.id.tvSpecsGrid)).setText(String.format(Locale.US,
                "Transmission: %s   •   Fuel: %s\nSeats: %d   •   Doors: %d   •   Mileage: %.0f km\nHub: %s   •   Plate: %s",
                vehicle.getTransmission(), vehicle.getFuelType(),
                vehicle.getSeats(), vehicle.getDoors(), vehicle.getMileageKm(),
                vehicle.getLocation(), vehicle.getMaskedPlate()));

        ChipGroup featuresGroup = findViewById(R.id.chipGroupFeatures);
        featuresGroup.removeAllViews();
        for (String f : vehicle.getFeatures()) {
            Chip c = new Chip(this);
            c.setText(f);
            c.setClickable(false);
            featuresGroup.addView(c);
        }

        List<String> imgs = vehicle.getImageUrls().isEmpty()
                ? List.of("") : vehicle.getImageUrls();
        ViewPager2 vp = findViewById(R.id.vpGallery);
        TextView tvCounter = findViewById(R.id.tvImageCounter);
        vp.setAdapter(new GalleryAdapter(imgs));
        tvCounter.setText("1 / " + imgs.size());
        vp.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                tvCounter.setText((position + 1) + " / " + imgs.size());
            }
        });
    }

    private void loadBookedSlots() {
        repo.fetchBookedSlots(vehicle.getId(), new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(List<BookedSlot> slots) {
                runOnUiThread(() -> {
                    bookedSlots = slots;
                    if (slots.isEmpty()) {
                        tvBookedWindows.setText("All upcoming dates are currently open.");
                    } else {
                        StringBuilder sb = new StringBuilder("Unavailable reserved windows:\n");
                        for (BookedSlot s : slots) {
                            sb.append("• ").append(IndianFormat.date(s.getPickupDateMs()))
                              .append(" – ").append(IndianFormat.date(s.getReturnDateMs())).append("\n");
                        }
                        tvBookedWindows.setText(sb.toString().trim());
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> tvBookedWindows.setText("Could not check availability: " + message));
            }
        });
    }

    private void openDatePicker() {
        long todayUtc = MaterialDatePicker.todayInUtcMilliseconds();
        CalendarConstraints.Builder constraints = new CalendarConstraints.Builder()
                .setStart(todayUtc)
                .setValidator(new BookedDateValidator(todayUtc, bookedSlots));

        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select Pickup & Return Dates")
                .setCalendarConstraints(constraints.build())
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection.first == null || selection.second == null) return;
            // Normalize pickup 10:00 AM local, return 10:00 AM local
            long tenHours = 10L * 60L * 60L * 1000L;
            long offset = TimeZone.getDefault().getRawOffset();
            long startMs = selection.first - offset + tenHours;
            long endMs = selection.second - offset + tenHours;
            if (endMs <= startMs) {
                endMs = startMs + PricingCalculator.MS_PER_DAY;
            }

            if (PricingCalculator.hasConflict(startMs, endMs, bookedSlots)) {
                Toast.makeText(this, "Selected range overlaps an existing reservation.", Toast.LENGTH_LONG).show();
                return;
            }

            selectedPickupMs = startMs;
            selectedReturnMs = endMs;
            tvSelectedDates.setText("Pickup: " + IndianFormat.date(selectedPickupMs) + " (10:00 IST)  →  Return: " + IndianFormat.date(selectedReturnMs) + " (10:00 IST)");
            computeQuote();
        });

        picker.show(getSupportFragmentManager(), "date_range_picker");
    }

    private void computeQuote() {
        tvQuoteSummary.setText("Calculating quote...");
        btnContinue.setEnabled(false);

        repo.calculateQuote(vehicle, selectedPickupMs, selectedReturnMs, depositMultiplier,
                new DriveRentRepository.Callback<>() {
                    @Override
                    public void onSuccess(BookingQuote q) {
                        runOnUiThread(() -> {
                            currentQuote = q;
                            StringBuilder sb = new StringBuilder();
                            sb.append(String.format(Locale.US, "Rental (%d days × %s): %s\n",
                                    q.getRentalDays(), IndianFormat.inr(q.getDailyRate()), IndianFormat.inr(q.getSubtotal())));
                            if (q.getDiscountAmount() > 0) {
                                sb.append("Weekly Discount: -" + IndianFormat.inr(q.getDiscountAmount()) + "\n");
                            }
                            sb.append(String.format(Locale.US, "GST (%.0f%%): %s\n",
                                    q.getTaxRate() * 100, IndianFormat.inr(q.getTaxAmount())));
                            sb.append("Refundable Deposit: " + IndianFormat.inr(q.getSecurityDeposit()) + "\n");
                            sb.append("Estimated Total: " + IndianFormat.inr(q.getTotalAmount()));
                            tvQuoteSummary.setText(sb.toString());

                            boolean bookable = !"maintenance".equalsIgnoreCase(vehicle.getStatus())
                                    && !"archived".equalsIgnoreCase(vehicle.getStatus());
                            btnContinue.setEnabled(bookable);
                            btnContinue.setText(bookable
                                    ? "Continue to Booking (" + IndianFormat.inr(q.getTotalAmount()) + ")"
                                    : "Currently in Maintenance");
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> tvQuoteSummary.setText("Quote error: " + message));
                    }
                });
    }

    private static class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.GVH> {
        private final List<String> urls;
        GalleryAdapter(List<String> urls) { this.urls = urls; }

        @NonNull
        @Override
        public GVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gallery_image, parent, false);
            return new GVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull GVH holder, int position) {
            Glide.with(holder.iv.getContext())
                    .load(urls.get(position))
                    .placeholder(R.drawable.ic_brand_car)
                    .centerCrop()
                    .into(holder.iv);
        }

        @Override
        public int getItemCount() { return urls.size(); }

        static class GVH extends RecyclerView.ViewHolder {
            final ImageView iv;
            GVH(@NonNull View itemView) { super(itemView); iv = itemView.findViewById(R.id.ivGallerySlide); }
        }
    }

    static class BookedDateValidator implements CalendarConstraints.DateValidator {
        private final long minDateMs;
        private final List<BookedSlot> slots;

        BookedDateValidator(long minDateMs, List<BookedSlot> slots) {
            this.minDateMs = minDateMs;
            this.slots = slots != null ? slots : new ArrayList<>();
        }

        protected BookedDateValidator(Parcel in) {
            this.minDateMs = in.readLong();
            int size = in.readInt();
            this.slots = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                slots.add(new BookedSlot("", in.readLong(), in.readLong(), "confirmed"));
            }
        }

        @Override
        public boolean isValid(long date) {
            if (date < minDateMs) return false;
            long dayEnd = date + PricingCalculator.MS_PER_DAY;
            for (BookedSlot s : slots) {
                if (date >= s.getPickupDateMs() && dayEnd <= s.getReturnDateMs()) {
                    return false;
                }
            }
            return true;
        }

        @Override public int describeContents() { return 0; }

        @Override
        public void writeToParcel(@NonNull Parcel dest, int flags) {
            dest.writeLong(minDateMs);
            dest.writeInt(slots.size());
            for (BookedSlot s : slots) {
                dest.writeLong(s.getPickupDateMs());
                dest.writeLong(s.getReturnDateMs());
            }
        }

        public static final Creator<BookedDateValidator> CREATOR = new Creator<>() {
            @Override public BookedDateValidator createFromParcel(Parcel in) { return new BookedDateValidator(in); }
            @Override public BookedDateValidator[] newArray(int size) { return new BookedDateValidator[size]; }
        };
    }
}
