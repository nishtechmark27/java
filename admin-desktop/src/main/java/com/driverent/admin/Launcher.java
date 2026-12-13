package com.driverent.admin;

/**
 * Plain launcher entry point so JavaFX can load from the classpath across Windows and macOS
 * without requiring explicit --module-path flags.
 */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        DriveRentAdminApp.main(args);
    }
}
