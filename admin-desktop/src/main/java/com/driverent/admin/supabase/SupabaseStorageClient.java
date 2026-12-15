package com.driverent.admin.supabase;

import com.driverent.admin.config.SupabaseConfig;
import com.driverent.admin.model.AdminUser;

import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;

/**
 * Uploads vehicle imagery to Supabase Storage (`vehicle-images` bucket).
 */
public class SupabaseStorageClient {
    private final HttpClient httpClient;
    private final SupabaseConfig config;
    private final SupabaseAuthClient authClient;

    public SupabaseStorageClient(SupabaseConfig config, SupabaseAuthClient authClient) {
        this.config = config;
        this.authClient = authClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public String uploadVehicleImage(File file, String vehicleId, AdminUser user) {
        if (file == null || !file.exists()) {
            throw new SupabaseApiException(400, "FILE_NOT_FOUND", "Selected image file does not exist.");
        }
        String lower = file.getName().toLowerCase();
        String contentType = lower.endsWith(".png") ? "image/png"
                : lower.endsWith(".webp") ? "image/webp" : "image/jpeg";

        String safeName = System.currentTimeMillis() + "_" + file.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
        String objectPath = vehicleId + "/" + safeName;
        String bucket = config.getVehicleBucket();
        String token = authClient.ensureValidAccessToken(user);

        String uploadUrl = String.format("%s/storage/v1/object/%s/%s",
                config.getSupabaseUrl(), bucket, objectPath);

        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .header("apikey", config.getPublishableKey())
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", contentType)
                    .header("x-upsert", "true")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw new SupabaseApiException(resp.statusCode(), "STORAGE_ERROR", "Image upload failed: " + resp.body());
            }
            return String.format("%s/storage/v1/object/public/%s/%s/%s",
                    config.getSupabaseUrl(), bucket,
                    URLEncoder.encode(vehicleId, StandardCharsets.UTF_8),
                    URLEncoder.encode(safeName, StandardCharsets.UTF_8));
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "STORAGE_ERROR", "Image upload failed: " + e.getMessage());
        }
    }
}
