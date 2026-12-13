package com.driverent.customer.ui.explore;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.driverent.customer.R;
import com.driverent.customer.model.Vehicle;
import com.driverent.customer.util.IndianFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VehicleAdapter extends RecyclerView.Adapter<VehicleAdapter.VH> {
    public interface OnVehicleClickListener {
        void onVehicleClick(Vehicle vehicle);
    }

    private final List<Vehicle> items = new ArrayList<>();
    private final OnVehicleClickListener listener;

    public VehicleAdapter(OnVehicleClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Vehicle> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vehicle, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Vehicle v = items.get(position);
        h.tvTitle.setText(v.getTitle());
        h.tvCategory.setText(v.getCategoryName() != null ? v.getCategoryName().toUpperCase(Locale.US) : "FLEET");
        h.tvLocation.setText(v.getLocation());
        h.tvSpecs.setText(String.format(Locale.US, "%s • %s • %d seats",
                v.getTransmission(), v.getFuelType(), v.getSeats()));
        h.tvPrice.setText(IndianFormat.inr(v.getDailyRate()) + "/day");
        h.tvRating.setText(String.format(Locale.US, "%.1f", v.getRating()));

        String status = v.getStatus() != null ? v.getStatus().toUpperCase(Locale.US) : "AVAILABLE";
        h.tvStatus.setText(status);
        int color = "AVAILABLE".equals(status) ? R.color.dr_green
                : "MAINTENANCE".equals(status) ? R.color.dr_amber : R.color.dr_blue;
        h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), color));

        Glide.with(h.itemView.getContext())
                .load(v.getPrimaryImageUrl())
                .placeholder(R.drawable.ic_brand_car)
                .centerCrop()
                .into(h.ivVehicle);

        h.itemView.setOnClickListener(view -> listener.onVehicleClick(v));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivVehicle;
        final TextView tvStatus, tvRating, tvCategory, tvLocation, tvTitle, tvSpecs, tvPrice;

        VH(@NonNull View itemView) {
            super(itemView);
            ivVehicle = itemView.findViewById(R.id.ivVehicle);
            tvStatus = itemView.findViewById(R.id.tvStatusBadge);
            tvRating = itemView.findViewById(R.id.tvRating);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSpecs = itemView.findViewById(R.id.tvSpecs);
            tvPrice = itemView.findViewById(R.id.tvPrice);
        }
    }
}
