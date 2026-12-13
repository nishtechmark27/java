package com.driverent.customer.ui.support;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.driverent.customer.R;
import com.google.android.material.tabs.TabLayout;

public class LegalActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_legal);

        findViewById(R.id.btnBackLegal).setOnClickListener(v -> finish());
        TextView tvBody = findViewById(R.id.tvLegalBody);
        TabLayout tabs = findViewById(R.id.legalTabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                tvBody.setText(tab.getPosition() == 0 ? R.string.terms_content : R.string.privacy_content);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }
}
