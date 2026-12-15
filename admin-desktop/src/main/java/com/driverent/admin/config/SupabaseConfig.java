package com.driverent.admin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Stores non-secret Supabase client configuration (Project URL & Publishable Key).
 * Never stores service-role / secret keys in the desktop client.
 */
public class SupabaseConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private String supabaseUrl = "https://dzstfpcfhiygahcalkkc.supabase.co";
    private String publishableKey = "sb_publishable_Sk7NSgjbEuGSNxJacXaB2A_ByLrWeL3";
    private String vehicleBucket = "vehicle-images";

    public static Path getDefaultConfigPath() {
        return Paths.get(System.getProperty("user.home"), ".driverent", "desktop-supabase-config.json");
    }

    public static SupabaseConfig load() {
        return load(getDefaultConfigPath());
    }

    public static SupabaseConfig load(Path path) {
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                SupabaseConfig cfg = GSON.fromJson(json, SupabaseConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception ignored) {}
        }
        SupabaseConfig cfg = new SupabaseConfig();
        String envUrl = System.getenv("DRIVERENT_SUPABASE_URL");
        String envKey = System.getenv("DRIVERENT_SUPABASE_KEY");
        if (envUrl != null && !envUrl.isBlank()) cfg.setSupabaseUrl(envUrl);
        if (envKey != null && !envKey.isBlank()) cfg.setPublishableKey(envKey);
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
        return supabaseUrl != null && !supabaseUrl.isBlank()
                && publishableKey != null && !publishableKey.isBlank();
    }

    public String getSupabaseUrl() { return supabaseUrl; }
    public void setSupabaseUrl(String supabaseUrl) {
        this.supabaseUrl = supabaseUrl != null ? supabaseUrl.trim().replaceAll("/+$", "") : "";
    }
    public String getPublishableKey() { return publishableKey; }
    public void setPublishableKey(String publishableKey) {
        this.publishableKey = publishableKey != null ? publishableKey.trim() : "";
    }
    public String getVehicleBucket() { return vehicleBucket; }
    public void setVehicleBucket(String vehicleBucket) {
        this.vehicleBucket = vehicleBucket != null && !vehicleBucket.isBlank() ? vehicleBucket.trim() : "vehicle-images";
    }
}
