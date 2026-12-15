package com.driverent.admin.config;

import com.driverent.admin.service.DriveRentService;

public class AppContext {
    private static AppContext instance;
    private final SupabaseConfig supabaseConfig;
    private final DriveRentService service;

    private AppContext() {
        this.supabaseConfig = SupabaseConfig.load();
        this.service = new DriveRentService(this.supabaseConfig);
    }

    public static synchronized AppContext get() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }

    public SupabaseConfig getSupabaseConfig() { return supabaseConfig; }
    public DriveRentService getService() { return service; }
}
