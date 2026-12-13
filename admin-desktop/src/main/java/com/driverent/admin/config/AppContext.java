package com.driverent.admin.config;

import com.driverent.admin.service.DriveRentService;

public class AppContext {
    private static AppContext instance;
    private final FirebaseConfig firebaseConfig;
    private final DriveRentService service;

    private AppContext() {
        this.firebaseConfig = FirebaseConfig.load();
        this.service = new DriveRentService(this.firebaseConfig);
    }

    public static synchronized AppContext get() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }

    public FirebaseConfig getFirebaseConfig() { return firebaseConfig; }
    public DriveRentService getService() { return service; }
}
