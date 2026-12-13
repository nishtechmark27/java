package com.driverent.customer.ui.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.AppNotification;
import com.driverent.customer.ui.booking.BookingDetailActivity;
import com.driverent.customer.ui.main.MainActivity;
import com.driverent.customer.util.IndianFormat;

import java.util.ArrayList;
import java.util.List;

public class NotificationsFragment extends Fragment {
    private final DriveRentRepository repo = DriveRentRepository.get();
    private final List<AppNotification> items = new ArrayList<>();
    private NotifAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvEmpty = view.findViewById(R.id.tvEmptyNotifs);
        RecyclerView rv = view.findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NotifAdapter();
        rv.setAdapter(adapter);

        view.findViewById(R.id.btnMarkAllRead).setOnClickListener(v -> {
            for (AppNotification n : items) {
                if (!n.isRead()) {
                    n.setRead(true);
                    repo.markNotificationRead(n.getId());
                }
            }
            adapter.notifyDataSetChanged();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).refreshUnreadBadge();
            }
        });

        load();
    }

    private void load() {
        repo.fetchNotifications(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(List<AppNotification> result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    items.clear();
                    items.addAll(result);
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    tvEmpty.setText("Error: " + message);
                    tvEmpty.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.NVH> {
        @NonNull
        @Override
        public NVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
            return new NVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull NVH h, int pos) {
            AppNotification n = items.get(pos);
            h.title.setText(n.getTitle());
            h.body.setText(n.getBody());
            h.time.setText(IndianFormat.dateTime(n.getCreatedAtMs()));
            h.dot.setVisibility(n.isRead() ? View.GONE : View.VISIBLE);

            h.itemView.setOnClickListener(v -> {
                if (!n.isRead()) {
                    n.setRead(true);
                    repo.markNotificationRead(n.getId());
                    notifyItemChanged(pos);
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).refreshUnreadBadge();
                    }
                }
                if (n.getRelatedBookingId() != null && !n.getRelatedBookingId().isEmpty()) {
                    Intent i = new Intent(requireContext(), BookingDetailActivity.class);
                    i.putExtra("bookingId", n.getRelatedBookingId());
                    startActivity(i);
                }
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class NVH extends RecyclerView.ViewHolder {
            final TextView title, body, time, dot;
            NVH(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tvNotifTitle);
                body = itemView.findViewById(R.id.tvNotifBody);
                time = itemView.findViewById(R.id.tvNotifTime);
                dot = itemView.findViewById(R.id.tvUnreadDot);
            }
        }
    }
}
