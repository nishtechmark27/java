package com.driverent.customer.ui.explore;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.Category;
import com.driverent.customer.model.Vehicle;
import com.driverent.customer.ui.vehicle.VehicleDetailActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ExploreFragment extends Fragment {
    private final DriveRentRepository repo = DriveRentRepository.get();

    private TextInputEditText etSearch;
    private ChipGroup chipGroup;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private LinearLayout layoutEmpty;
    private TextView tvEmpty;
    private VehicleAdapter adapter;

    private final List<Vehicle> allVehicles = new ArrayList<>();
    private final List<Category> allCategories = new ArrayList<>();

    private String selectedCategoryId = "ALL";
    private String sortBy = "Recommended";
    private String filterTransmission = "All";
    private String filterFuel = "All";
    private double maxPrice = 10000;
    private boolean availableOnly = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        etSearch = view.findViewById(R.id.etSearch);
        chipGroup = view.findViewById(R.id.chipGroupCategories);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        progressBar = view.findViewById(R.id.progressExplore);
        layoutEmpty = view.findViewById(R.id.layoutEmptyExplore);
        tvEmpty = view.findViewById(R.id.tvEmptyExplore);

        RecyclerView rv = view.findViewById(R.id.rvVehicles);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new VehicleAdapter(vehicle -> {
            Intent intent = new Intent(requireContext(), VehicleDetailActivity.class);
            intent.putExtra("vehicle", vehicle);
            double mult = 1.0;
            for (Category c : allCategories) {
                if (c.getId() != null && c.getId().equals(vehicle.getCategoryId())) {
                    mult = c.getDepositMultiplier();
                }
            }
            intent.putExtra("depositMultiplier", mult);
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        view.findViewById(R.id.btnFilter).setOnClickListener(v -> showFilterDialog());
        view.findViewById(R.id.btnResetFilters).setOnClickListener(v -> resetFilters());
        swipeRefresh.setOnRefreshListener(this::loadData);

        loadData();
    }

    private void loadData() {
        progressBar.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);

        repo.fetchCategories(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(List<Category> cats) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    allCategories.clear();
                    allCategories.addAll(cats);
                    renderCategoryChips(cats);
                });
            }
            @Override public void onError(String message) {}
        });

        repo.fetchVehicles(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(List<Vehicle> vehicles) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    allVehicles.clear();
                    allVehicles.addAll(vehicles);
                    applyFilters();
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    tvEmpty.setText("Could not load vehicles: " + message);
                    layoutEmpty.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void renderCategoryChips(List<Category> cats) {
        chipGroup.removeAllViews();
        addChip("ALL", "All", true);
        for (Category c : cats) {
            addChip(c.getId(), c.getName(), false);
        }
    }

    private void addChip(String id, String label, boolean checked) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setOnClickListener(v -> {
            selectedCategoryId = id;
            applyFilters();
        });
        chipGroup.addView(chip);
    }

    private void applyFilters() {
        String q = etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
        List<Vehicle> filtered = new ArrayList<>();
        for (Vehicle v : allVehicles) {
            boolean matchesQ = q.isEmpty()
                    || (v.getTitle() != null && v.getTitle().toLowerCase(Locale.US).contains(q))
                    || (v.getLocation() != null && v.getLocation().toLowerCase(Locale.US).contains(q))
                    || (v.getCategoryName() != null && v.getCategoryName().toLowerCase(Locale.US).contains(q));
            boolean matchesCat = "ALL".equals(selectedCategoryId) || selectedCategoryId.equals(v.getCategoryId());
            boolean matchesTrans = "All".equals(filterTransmission) || filterTransmission.equalsIgnoreCase(v.getTransmission());
            boolean matchesFuel = "All".equals(filterFuel) || filterFuel.equalsIgnoreCase(v.getFuelType());
            boolean matchesPrice = v.getDailyRate() <= maxPrice;
            boolean matchesAvail = !availableOnly || "available".equalsIgnoreCase(v.getStatus());

            if (matchesQ && matchesCat && matchesTrans && matchesFuel && matchesPrice && matchesAvail) {
                filtered.add(v);
            }
        }

        if ("Price: Low to High".equals(sortBy)) {
            filtered.sort(Comparator.comparingDouble(Vehicle::getDailyRate));
        } else if ("Price: High to Low".equals(sortBy)) {
            filtered.sort((a, b) -> Double.compare(b.getDailyRate(), a.getDailyRate()));
        } else if ("Top Rated".equals(sortBy)) {
            filtered.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
        } else {
            // Prioritize nearby Sullia / Dakshina Kannada / Karnataka hubs first
            filtered.sort((a, b) -> Integer.compare(locationRank(a.getLocation()), locationRank(b.getLocation())));
        }

        adapter.submitList(filtered);
        layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private int locationRank(String loc) {
        if (loc == null) return 3;
        String lower = loc.toLowerCase(Locale.US);
        if (lower.contains("sullia")) return 0;
        if (lower.contains("dakshina kannada") || lower.contains("puttur") || lower.contains("subrahmanya") || lower.contains("mangaluru")) return 1;
        if (lower.contains("karnataka")) return 2;
        return 3;
    }

    private void resetFilters() {
        etSearch.setText("");
        selectedCategoryId = "ALL";
        sortBy = "Recommended";
        filterTransmission = "All";
        filterFuel = "All";
        maxPrice = 10000;
        availableOnly = false;
        if (chipGroup.getChildCount() > 0) ((Chip) chipGroup.getChildAt(0)).setChecked(true);
        applyFilters();
    }

    private void showFilterDialog() {
        FilterBottomSheetDialog dlg = new FilterBottomSheetDialog(
                sortBy, filterTransmission, filterFuel, (int) maxPrice, availableOnly,
                (s, t, f, mp, avail) -> {
                    sortBy = s;
                    filterTransmission = t;
                    filterFuel = f;
                    maxPrice = mp;
                    availableOnly = avail;
                    applyFilters();
                });
        dlg.show(getParentFragmentManager(), "filter_dialog");
    }
}
