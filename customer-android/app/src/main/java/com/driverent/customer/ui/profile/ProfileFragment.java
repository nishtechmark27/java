package com.driverent.customer.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.UserProfile;
import com.driverent.customer.ui.auth.AuthActivity;
import com.driverent.customer.ui.support.LegalActivity;
import com.driverent.customer.ui.support.SupportActivity;
import com.driverent.customer.util.IndianFormat;
import com.google.android.material.textfield.TextInputEditText;

public class ProfileFragment extends Fragment {
    private final DriveRentRepository repo = DriveRentRepository.get();

    private ImageView ivAvatar;
    private TextView tvEmail, tvLicenseStatus;
    private TextInputEditText etName, etPhone, etAddress, etCity, etDistrict, etState, etPinCode, etLicenseNum, etLicenseExp;
    private UserProfile currentProfile = new UserProfile();

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    repo.uploadAvatar(uri, new DriveRentRepository.Callback<>() {
                        @Override
                        public void onSuccess(String url) {
                            if (!isAdded()) return;
                            requireActivity().runOnUiThread(() -> {
                                Glide.with(ProfileFragment.this).load(url).circleCrop().into(ivAvatar);
                                Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show();
                            });
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
                        }
                    });
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ivAvatar = view.findViewById(R.id.ivProfileAvatar);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvLicenseStatus = view.findViewById(R.id.tvLicenseStatus);
        etName = view.findViewById(R.id.etProfileName);
        etPhone = view.findViewById(R.id.etProfilePhone);
        etAddress = view.findViewById(R.id.etProfileAddress);
        etCity = view.findViewById(R.id.etProfileCity);
        etDistrict = view.findViewById(R.id.etProfileDistrict);
        etState = view.findViewById(R.id.etProfileState);
        etPinCode = view.findViewById(R.id.etProfilePinCode);
        etLicenseNum = view.findViewById(R.id.etLicenseNumber);
        etLicenseExp = view.findViewById(R.id.etLicenseExpiry);

        view.findViewById(R.id.btnChangeAvatar).setOnClickListener(v ->
                pickMedia.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        view.findViewById(R.id.btnSaveProfile).setOnClickListener(v -> saveProfile());
        view.findViewById(R.id.btnSupport).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SupportActivity.class)));
        view.findViewById(R.id.btnLegal).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LegalActivity.class)));
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            repo.logout();
            Intent i = new Intent(requireContext(), AuthActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });

        loadProfile();
    }

    private void loadProfile() {
        repo.fetchCurrentUserProfile(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(UserProfile p) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    currentProfile = p;
                    tvEmail.setText(p.getEmail());
                    etName.setText(p.getFullName());
                    etPhone.setText(p.getPhone());
                    etAddress.setText(p.getAddress());
                    etCity.setText(p.getCity());
                    etDistrict.setText(p.getDistrict());
                    etState.setText(p.getState());
                    etPinCode.setText(p.getPinCode());
                    etLicenseNum.setText(p.getDriverLicenseNumber());
                    etLicenseExp.setText(p.getDriverLicenseExpiry());
                    tvLicenseStatus.setText(p.isLicenseVerified()
                            ? "Driver License: Verified" : "Driver License: Pending Review");
                    tvLicenseStatus.setTextColor(ContextCompat.getColor(requireContext(),
                            p.isLicenseVerified() ? R.color.dr_green : R.color.dr_amber));

                    if (p.getAvatarUrl() != null && !p.getAvatarUrl().isEmpty()) {
                        Glide.with(ProfileFragment.this).load(p.getAvatarUrl()).circleCrop().into(ivAvatar);
                    }
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void saveProfile() {
        String name = text(etName);
        if (name.length() < 2) {
            Toast.makeText(requireContext(), "Full name is required.", Toast.LENGTH_SHORT).show();
            return;
        }
        String pin = text(etPinCode);
        if (!pin.isEmpty() && !IndianFormat.isValidPinCode(pin)) {
            Toast.makeText(requireContext(), "Enter a valid 6-digit Indian PIN code (e.g. 574239).", Toast.LENGTH_SHORT).show();
            return;
        }
        currentProfile.setFullName(name);
        currentProfile.setPhone(text(etPhone));
        currentProfile.setAddress(text(etAddress));
        currentProfile.setCity(text(etCity).isEmpty() ? "Sullia" : text(etCity));
        currentProfile.setDistrict(text(etDistrict).isEmpty() ? "Dakshina Kannada" : text(etDistrict));
        currentProfile.setState(text(etState).isEmpty() ? "Karnataka" : text(etState));
        currentProfile.setPinCode(pin.isEmpty() ? "574239" : pin);
        currentProfile.setDriverLicenseNumber(text(etLicenseNum));
        currentProfile.setDriverLicenseExpiry(text(etLicenseExp));

        repo.updateUserProfile(currentProfile, new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), "Profile saved", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
