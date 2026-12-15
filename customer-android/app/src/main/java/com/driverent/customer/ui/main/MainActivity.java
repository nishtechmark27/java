package com.driverent.customer.ui.main;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.driverent.customer.R;
import com.driverent.customer.data.DriveRentRepository;
import com.driverent.customer.ui.booking.BookingsFragment;
import com.driverent.customer.ui.explore.ExploreFragment;
import com.driverent.customer.ui.notifications.NotificationsFragment;
import com.driverent.customer.ui.profile.ProfileFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView demoBanner = findViewById(R.id.tvMainDemoBanner);
        if (!DriveRentRepository.get().isLiveSupabase()) {
            demoBanner.setVisibility(View.VISIBLE);
        }

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_explore) loadFragment(new ExploreFragment());
            else if (id == R.id.nav_bookings) loadFragment(new BookingsFragment());
            else if (id == R.id.nav_notifications) loadFragment(new NotificationsFragment());
            else if (id == R.id.nav_profile) loadFragment(new ProfileFragment());
            return true;
        });

        if (savedInstanceState == null) {
            loadFragment(new ExploreFragment());
        }
        refreshUnreadBadge();
    }

    public void switchToTab(int menuItemId) {
        bottomNav.setSelectedItemId(menuItemId);
    }

    public void refreshUnreadBadge() {
        DriveRentRepository.get().fetchNotifications(new DriveRentRepository.Callback<>() {
            @Override
            public void onSuccess(java.util.List<com.driverent.customer.model.AppNotification> result) {
                int unread = 0;
                for (var n : result) if (!n.isRead()) unread++;
                int finalUnread = unread;
                runOnUiThread(() -> {
                    BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_notifications);
                    badge.setVisible(finalUnread > 0);
                    badge.setNumber(finalUnread);
                });
            }
            @Override public void onError(String message) {}
        });
    }

    private void loadFragment(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, f)
                .commit();
    }
}
