package com.driverent.admin.firebase;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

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
 * Uploads vehicle imagery to Firebase Storage REST API authenticated with Admin ID Token.
 */
public class FirebaseStorageClient {
    private static final Gson GSON = new Gson();
    private final HttpClient httpClient;
    private final FirebaseConfig config;
    private final FirebaseAuthClient authClient;

    public FirebaseStorageClient(FirebaseConfig config, FirebaseAuthClient authClient) {
        this.config = config;
        this.authClient = authClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public String uploadVehicleImage(File file, String vehicleId, AdminUser user) {
        if (file == null || !file.exists()) {
            throw new FirebaseApiException(400, "FILE_NOT_FOUND", "Selected image file does not exist.");
        }
        String lower = file.getName().toLowerCase();
        String contentType;
        if (lower.endsWith(".png")) contentType = "image/png";
        else if (lower.endsWith(".webp")) contentType = "image/webp";
        else contentType = "image/jpeg";

        String safeName = System.currentTimeMillis() + "_" + file.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
        String objectPath = "vehicles/" + vehicleId + "/" + safeName;
        String bucket = config.effectiveStorageBucket();
        String idToken = authClient.ensureValidIdToken(user);

        String baseHost = config.isUseEmulator()
                ? String.format("http://%s:%d", config.getEmulatorHost(), config.getStorageEmulatorPort())
                : "https://firebasestorage.googleapis.com";

        String uploadUrl = String.format("%s/v0/b/%s/o?uploadType=media&name=%s",
                baseHost, bucket, URLEncoder.encode(objectPath, StandardCharsets.UTF_8));

        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .header("Authorization", "Bearer " + idToken)
                    .header("Content-Type", contentType)
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw new FirebaseApiException(resp.statusCode(), "STORAGE_ERROR", "Image upload failed: " + resp.body());
            }
            JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
            String token = json != null && json.has("downloadTokens") ? json.get("downloadTokens").getAsString() : "";
            String encodedPath = URLEncoder.encode(objectPath, StandardCharsets.UTF_8);
            if (!token.isBlank()) {
                return String.format("%s/v0/b/%s/o/%s?alt=media&token=%s", baseHost, bucket, encodedPath, token);
            }
            return String.format("%s/v0/b/%s/o/%s?alt=media", baseHost, bucket, encodedPath);
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "STORAGE_ERROR", "Image upload failed: " + e.getMessage());
        }
    }
}
