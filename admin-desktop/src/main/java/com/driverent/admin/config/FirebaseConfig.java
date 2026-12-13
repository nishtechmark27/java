package com.driverent.admin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Persists non-secret Firebase client configuration (Project ID, Web API Key, Bucket, Emulator toggle)
 * in the user's home directory (~/.driverent/desktop-config.json). Never embeds service account keys.
 */
public class FirebaseConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private String projectId = "";
    private String webApiKey = "";
    private String storageBucket = "";
    private String functionsRegion = "us-central1";
    private boolean useEmulator = false;
    private String emulatorHost = "127.0.0.1";
    private int authEmulatorPort = 9099;
    private int firestoreEmulatorPort = 8080;
    private int functionsEmulatorPort = 5001;
    private int storageEmulatorPort = 9199;

    public static Path getDefaultConfigPath() {
        return Paths.get(System.getProperty("user.home"), ".driverent", "desktop-config.json");
    }

    public static FirebaseConfig load() {
        return load(getDefaultConfigPath());
    }

    public static FirebaseConfig load(Path path) {
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                FirebaseConfig cfg = GSON.fromJson(json, FirebaseConfig.class);
                if (cfg != null) {
                    return cfg;
                }
            } catch (Exception ignored) {
            }
        }
        FirebaseConfig cfg = new FirebaseConfig();
        // Allow environment overrides for CI/automated testing
        String envProject = System.getenv("DRIVERENT_FIREBASE_PROJECT_ID");
        String envApiKey = System.getenv("DRIVERENT_FIREBASE_WEB_API_KEY");
        String envEmulator = System.getenv("DRIVERENT_USE_EMULATOR");
        if (envProject != null && !envProject.isBlank()) cfg.setProjectId(envProject.trim());
        if (envApiKey != null && !envApiKey.isBlank()) cfg.setWebApiKey(envApiKey.trim());
        if ("true".equalsIgnoreCase(envEmulator)) cfg.setUseEmulator(true);
        return cfg;
    }

    public void save() throws IOException {
        save(getDefaultConfigPath());
    }

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
    }

    public boolean isConfigured() {
        if (useEmulator) {
            return projectId != null && !projectId.isBlank();
        }
        return projectId != null && !projectId.isBlank()
                && webApiKey != null && !webApiKey.isBlank();
    }

    public String effectiveStorageBucket() {
        if (storageBucket != null && !storageBucket.isBlank()) {
            return storageBucket.trim();
        }
        if (projectId != null && !projectId.isBlank()) {
            return projectId.trim() + ".firebasestorage.app";
        }
        return "";
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId != null ? projectId.trim() : ""; }
    public String getWebApiKey() { return webApiKey; }
    public void setWebApiKey(String webApiKey) { this.webApiKey = webApiKey != null ? webApiKey.trim() : ""; }
    public String getStorageBucket() { return storageBucket; }
    public void setStorageBucket(String storageBucket) { this.storageBucket = storageBucket != null ? storageBucket.trim() : ""; }
    public String getFunctionsRegion() { return functionsRegion; }
    public void setFunctionsRegion(String functionsRegion) { this.functionsRegion = functionsRegion != null && !functionsRegion.isBlank() ? functionsRegion.trim() : "us-central1"; }
    public boolean isUseEmulator() { return useEmulator; }
    public void setUseEmulator(boolean useEmulator) { this.useEmulator = useEmulator; }
    public String getEmulatorHost() { return emulatorHost; }
    public void setEmulatorHost(String emulatorHost) { this.emulatorHost = emulatorHost != null && !emulatorHost.isBlank() ? emulatorHost.trim() : "127.0.0.1"; }
    public int getAuthEmulatorPort() { return authEmulatorPort; }
    public void setAuthEmulatorPort(int authEmulatorPort) { this.authEmulatorPort = authEmulatorPort; }
    public int getFirestoreEmulatorPort() { return firestoreEmulatorPort; }
    public void setFirestoreEmulatorPort(int firestoreEmulatorPort) { this.firestoreEmulatorPort = firestoreEmulatorPort; }
    public int getFunctionsEmulatorPort() { return functionsEmulatorPort; }
    public void setFunctionsEmulatorPort(int functionsEmulatorPort) { this.functionsEmulatorPort = functionsEmulatorPort; }
    public int getStorageEmulatorPort() { return storageEmulatorPort; }
    public void setStorageEmulatorPort(int storageEmulatorPort) { this.storageEmulatorPort = storageEmulatorPort; }
}
