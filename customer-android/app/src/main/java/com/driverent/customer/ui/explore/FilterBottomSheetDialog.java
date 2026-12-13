package com.driverent.customer.ui.explore;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.driverent.customer.R;
import com.driverent.customer.util.IndianFormat;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class FilterBottomSheetDialog extends BottomSheetDialogFragment {

    public interface OnApplyListener {
        void onApply(String sort, String transmission, String fuel, int maxPrice, boolean availableOnly);
    }

    private final String currentSort, currentTrans, currentFuel;
    private final int currentMaxPrice;
    private final boolean currentAvail;
    private final OnApplyListener listener;

    public FilterBottomSheetDialog(String sort, String trans, String fuel, int maxPrice, boolean avail, OnApplyListener listener) {
        this.currentSort = sort;
        this.currentTrans = trans;
        this.currentFuel = fuel;
        this.currentMaxPrice = maxPrice;
        this.currentAvail = avail;
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_filter_vehicles, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Spinner spSort = view.findViewById(R.id.spSort);
        Spinner spTrans = view.findViewById(R.id.spTransmission);
        Spinner spFuel = view.findViewById(R.id.spFuel);
        TextView tvMax = view.findViewById(R.id.tvMaxPriceLabel);
        SeekBar seek = view.findViewById(R.id.seekMaxPrice);
        CheckBox cbAvail = view.findViewById(R.id.cbAvailableOnly);

        String[] sorts = {"Recommended", "Price: Low to High", "Price: High to Low", "Top Rated"};
        String[] trans = {"All", "Automatic", "Manual"};
        String[] fuels = {"All", "Electric", "Hybrid", "Petrol", "Diesel"};

        setupSpinner(spSort, sorts, currentSort);
        setupSpinner(spTrans, trans, currentTrans);
        setupSpinner(spFuel, fuels, currentFuel);

        seek.setProgress(currentMaxPrice);
        tvMax.setText("Max Daily Rate: " + IndianFormat.inr(currentMaxPrice));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                int val = Math.max(1000, p);
                tvMax.setText("Max Daily Rate: " + IndianFormat.inr(val));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        cbAvail.setChecked(currentAvail);

        view.findViewById(R.id.btnClearFilter).setOnClickListener(v -> {
            listener.onApply("Recommended", "All", "All", 10000, false);
            dismiss();
        });

        view.findViewById(R.id.btnApplyFilter).setOnClickListener(v -> {
            listener.onApply(
                    spSort.getSelectedItem().toString(),
                    spTrans.getSelectedItem().toString(),
                    spFuel.getSelectedItem().toString(),
                    Math.max(1000, seek.getProgress()),
                    cbAvail.isChecked()
            );
            dismiss();
        });
    }

    private void setupSpinner(Spinner sp, String[] options, String selected) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, options);
        sp.setAdapter(adapter);
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(selected)) sp.setSelection(i);
        }
    }
}
