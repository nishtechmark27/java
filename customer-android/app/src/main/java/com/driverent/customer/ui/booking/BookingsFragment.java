package com.driverent.customer.ui.booking;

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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.Booking;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class BookingsFragment extends Fragment {
    private final DriveRentRepository repo = DriveRentRepository.get();
    private final List<Booking> allBookings = new ArrayList<>();
    private BookingAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvEmpty;
    private int currentTab = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        swipeRefresh = view.findViewById(R.id.swipeBookings);
        tvEmpty = view.findViewById(R.id.tvEmptyBookings);
        RecyclerView rv = view.findViewById(R.id.rvBookings);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(b -> {
            Intent i = new Intent(requireContext(), BookingDetailActivity.class);
            i.putExtra("bookingId", b.getId());
            startActivity(i);
        });
        rv.setAdapter(adapter);

        TabLayout tabs = view.findViewById(R.id.bookingTabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                filterBookings();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        swipeRefresh.setOnRefreshListener(this::loadBookings);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadBookings();
    }

    private void loadBookings() {
        repo.fetchUserBookings(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    swipeRefresh.setRefreshing(false);
                    allBookings.clear();
                    allBookings.addAll(result);
                    filterBookings();
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    swipeRefresh.setRefreshing(false);
                    tvEmpty.setText("Error loading bookings: " + message);
                    tvEmpty.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void filterBookings() {
        List<Booking> filtered = new ArrayList<>();
        for (Booking b : allBookings) {
            String st = b.getStatus() != null ? b.getStatus().toLowerCase() : "";
            if (currentTab == 0 && ("pending".equals(st) || "confirmed".equals(st))) {
                filtered.add(b);
            } else if (currentTab == 1 && "active".equals(st)) {
                filtered.add(b);
            } else if (currentTab == 2 && ("completed".equals(st) || "cancelled".equals(st) || "rejected".equals(st))) {
                filtered.add(b);
            }
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
