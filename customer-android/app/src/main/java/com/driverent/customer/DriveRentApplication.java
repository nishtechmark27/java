package com.driverent.customer;

import android.app.Application;
import android.content.Context;

public class DriveRentApplication extends Application {
    private static DriveRentApplication instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
    }

    public static Context getAppContext() {
        return instance != null ? instance.getApplicationContext() : null;
    }

    public static boolean isSupabaseConfigured() {
        return BuildConfig.SUPABASE_URL != null && !BuildConfig.SUPABASE_URL.isBlank()
                && BuildConfig.SUPABASE_PUBLISHABLE_KEY != null && !BuildConfig.SUPABASE_PUBLISHABLE_KEY.isBlank();
    }
}
