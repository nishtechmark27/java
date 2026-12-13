package com.driverent.customer;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

public class DriveRentApplication extends Application {
    private static final String TAG = "DriveRentApp";
    private static boolean firebaseAvailable = false;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp app = FirebaseApp.initializeApp(this);
                firebaseAvailable = (app != null);
            } else {
                firebaseAvailable = true;
            }
            if (firebaseAvailable) {
                FirebaseAppCheck appCheck = FirebaseAppCheck.getInstance();
                if (BuildConfig.DEBUG) {
                    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
                } else {
                    appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance());
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Firebase not configured yet (running in Demo Preview mode): " + e.getMessage());
            firebaseAvailable = false;
        }
    }

    public static boolean isFirebaseAvailable() {
        return firebaseAvailable;
    }
}
