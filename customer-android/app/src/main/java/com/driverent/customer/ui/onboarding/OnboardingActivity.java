package com.driverent.customer.ui.onboarding;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.ui.auth.AuthActivity;
import com.driverent.customer.ui.main.MainActivity;
import com.google.android.material.button.MaterialButton;

public class OnboardingActivity extends AppCompatActivity {
    private static final String PREFS = "driverent_prefs";
    private static final String KEY_SEEN = "onboarding_seen";

    private ViewPager2 viewPager;
    private TextView tvDots;
    private MaterialButton btnNext;

    private final String[][] slides = {
            {"Premium Fleet, Zero Hassle", "Browse verified EVs, sedans, SUVs, and executive vans with transparent daily pricing."},
            {"Real-Time Availability & Quotes", "Pick your exact dates on the live availability calendar with instant tax, deposit, and discount calculation."},
            {"Seamless Pickup & Live Updates", "Track approvals, rental milestones, and contactless pickup instructions directly from your phone."}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_SEEN, false)) {
            navigateNext();
            return;
        }

        setContentView(R.layout.activity_onboarding);
        viewPager = findViewById(R.id.viewPager);
        tvDots = findViewById(R.id.tvDots);
        btnNext = findViewById(R.id.btnNext);
        MaterialButton btnSkip = findViewById(R.id.btnSkip);

        viewPager.setAdapter(new SlideAdapter());
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int pos) {
                StringBuilder dots = new StringBuilder();
                for (int i = 0; i < slides.length; i++) {
                    dots.append(i == pos ? "●" : "○");
                    if (i < slides.length - 1) dots.append("  ");
                }
                tvDots.setText(dots.toString());
                btnNext.setText(pos == slides.length - 1 ? "Get Started" : "Next");
            }
        });

        btnSkip.setOnClickListener(v -> finishOnboarding());
        btnNext.setOnClickListener(v -> {
            if (viewPager.getCurrentItem() < slides.length - 1) {
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true);
            } else {
                finishOnboarding();
            }
        });
    }

    private void finishOnboarding() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_SEEN, true).apply();
        navigateNext();
    }

    private void navigateNext() {
        if (DriveRentRepository.get().isLiveSupabase() && DriveRentRepository.get().isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
        } else {
            startActivity(new Intent(this, AuthActivity.class));
        }
        finish();
    }

    private class SlideAdapter extends RecyclerView.Adapter<SlideAdapter.SlideVH> {
        @NonNull
        @Override
        public SlideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding_slide, parent, false);
            return new SlideVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull SlideVH holder, int position) {
            holder.title.setText(slides[position][0]);
            holder.desc.setText(slides[position][1]);
        }

        @Override
        public int getItemCount() {
            return slides.length;
        }

        class SlideVH extends RecyclerView.ViewHolder {
            final TextView title, desc;
            SlideVH(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tvSlideTitle);
                desc = itemView.findViewById(R.id.tvSlideDesc);
            }
        }
    }
}
