package com.driverent.customer.ui.support;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.google.android.material.textfield.TextInputEditText;

public class SupportActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support);

        findViewById(R.id.btnBackSupport).setOnClickListener(v -> finish());
        TextInputEditText etSubject = findViewById(R.id.etSupportSubject);
        TextInputEditText etCode = findViewById(R.id.etSupportBookingCode);
        TextInputEditText etMessage = findViewById(R.id.etSupportMessage);

        findViewById(R.id.btnSendSupport).setOnClickListener(v -> {
            String subject = etSubject.getText() != null ? etSubject.getText().toString().trim() : "";
            String code = etCode.getText() != null ? etCode.getText().toString().trim() : "";
            String msg = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
            if (subject.length() < 3 || msg.length() < 10) {
                Toast.makeText(this, "Enter a subject and detailed message (min 10 chars).", Toast.LENGTH_SHORT).show();
                return;
            }
            DriveRentRepository.get().submitSupportTicket(subject, msg, code, new DriveRentRepository.Callback<>() {
                @Override
                public void onSuccess(Void result) {
                    runOnUiThread(() -> {
                        Toast.makeText(SupportActivity.this, "Support ticket submitted.", Toast.LENGTH_LONG).show();
                        finish();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> Toast.makeText(SupportActivity.this, message, Toast.LENGTH_LONG).show());
                }
            });
        });
    }
}
