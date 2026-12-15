package com.driverent.customer.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.model.UserProfile;
import com.driverent.customer.ui.main.MainActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class AuthActivity extends AppCompatActivity {
    private boolean registerMode = false;
    private TextInputLayout tilFullName, tilPhone;
    private TextInputEditText etFullName, etPhone, etEmail, etPassword;
    private TextView tvError, tvDemoBanner;
    private ProgressBar progressBar;
    private MaterialButton btnSubmit, btnForgot, btnDemo;

    private final DriveRentRepository repo = DriveRentRepository.get();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        tilFullName = findViewById(R.id.tilFullName);
        tilPhone = findViewById(R.id.tilPhone);
        etFullName = findViewById(R.id.etFullName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tvError = findViewById(R.id.tvError);
        tvDemoBanner = findViewById(R.id.tvDemoBanner);
        progressBar = findViewById(R.id.progressAuth);
        btnSubmit = findViewById(R.id.btnSubmitAuth);
        btnForgot = findViewById(R.id.btnForgotPassword);
        btnDemo = findViewById(R.id.btnDemoPreview);
        TabLayout tabs = findViewById(R.id.authTabs);

        tvDemoBanner.setVisibility(View.VISIBLE);
        btnDemo.setVisibility(View.VISIBLE);

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                registerMode = tab.getPosition() == 1;
                tilFullName.setVisibility(registerMode ? View.VISIBLE : View.GONE);
                tilPhone.setVisibility(registerMode ? View.VISIBLE : View.GONE);
                btnForgot.setVisibility(registerMode ? View.GONE : View.VISIBLE);
                btnSubmit.setText(registerMode ? "Create Account" : "Sign In");
                tvError.setVisibility(View.GONE);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        btnSubmit.setOnClickListener(v -> submitAuth());
        btnForgot.setOnClickListener(v -> handleForgotPassword());
        btnDemo.setOnClickListener(v -> {
            repo.setDemoPreview(true);
            openMain();
        });
    }

    private void submitAuth() {
        String email = text(etEmail);
        String password = text(etPassword);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter a valid email address.");
            return;
        }
        if (password.length() < 6) {
            showError("Password must be at least 6 characters.");
            return;
        }

        setLoading(true);
        if (registerMode) {
            String fullName = text(etFullName);
            String phone = text(etPhone);
            if (fullName.length() < 2) {
                setLoading(false);
                showError("Enter your full name.");
                return;
            }
            repo.register(fullName, email, phone, password, authCallback);
        } else {
            repo.login(email, password, authCallback);
        }
    }

    private final DriveRentRepository.Callback<UserProfile> authCallback = new DriveRentRepository.Callback<>() {
        @Override
        public void onSuccess(UserProfile result) {
            runOnUiThread(() -> {
                setLoading(false);
                openMain();
            });
        }

        @Override
        public void onError(String message) {
            runOnUiThread(() -> {
                setLoading(false);
                showError(message);
            });
        }
    };

    private void handleForgotPassword() {
        String email = text(etEmail);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter your email address above first.");
            return;
        }
        setLoading(true);
        repo.sendPasswordReset(email, new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(Void result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(AuthActivity.this, "Password reset email sent to " + email, Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(message);
                });
            }
        });
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
        tvError.setVisibility(View.GONE);
    }

    private void showError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
