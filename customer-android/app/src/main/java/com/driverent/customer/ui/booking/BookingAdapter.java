package com.driverent.customer.ui.booking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.driverent.customer.R;
import com.driverent.customer.model.Booking;
import com.driverent.customer.util.IndianFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BVH> {
    public interface OnBookingClickListener {
        void onBookingClick(Booking booking);
    }

    private final List<Booking> items = new ArrayList<>();
    private final OnBookingClickListener listener;

    public BookingAdapter(OnBookingClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Booking> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);
        return new BVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull BVH h, int position) {
        Booking b = items.get(position);
        h.tvCode.setText(b.getBookingCode());
        h.tvVehicle.setText(b.getVehicleTitle());
        h.tvDates.setText(IndianFormat.date(b.getPickupDateMs()) + " → " + IndianFormat.date(b.getReturnDateMs())
                + " (" + b.getRentalDays() + "d)");
        h.tvPayment.setText("Payment: " + (b.getPaymentStatus() != null ? b.getPaymentStatus().replace('_', ' ') : "pending"));
        h.tvTotal.setText(IndianFormat.inr(b.getTotalAmount()));

        String st = b.getStatus() != null ? b.getStatus().toUpperCase(Locale.US) : "PENDING";
        h.tvStatus.setText(st);
        int color = switch (st) {
            case "CONFIRMED", "COMPLETED" -> R.color.dr_green;
            case "ACTIVE" -> R.color.dr_blue;
            case "CANCELLED", "REJECTED" -> R.color.dr_red;
            default -> R.color.dr_amber;
        };
        h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), color));
        h.itemView.setOnClickListener(v -> listener.onBookingClick(b));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BVH extends RecyclerView.ViewHolder {
        final TextView tvCode, tvStatus, tvVehicle, tvDates, tvPayment, tvTotal;
        BVH(@NonNull View itemView) {
            super(itemView);
            tvCode = itemView.findViewById(R.id.tvBookingCode);
            tvStatus = itemView.findViewById(R.id.tvBookingStatus);
            tvVehicle = itemView.findViewById(R.id.tvBookingVehicle);
            tvDates = itemView.findViewById(R.id.tvBookingDates);
            tvPayment = itemView.findViewById(R.id.tvBookingPayment);
            tvTotal = itemView.findViewById(R.id.tvBookingTotal);
        }
    }
}
