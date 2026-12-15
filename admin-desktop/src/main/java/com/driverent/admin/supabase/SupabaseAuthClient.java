package com.driverent.admin.supabase;

import com.driverent.admin.config.SupabaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/**
 * Authenticates administrators via Supabase GoTrue Auth REST API and verifies
 * active status in `public.admins` enforced by PostgreSQL Row-Level Security.
 */
public class SupabaseAuthClient {
    private static final Gson GSON = new Gson();
    private final HttpClient httpClient;
    private final SupabaseConfig config;

    public SupabaseAuthClient(SupabaseConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public AdminUser signInAndVerifyAdmin(String email, String password) {
        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        payload.addProperty("password", password);

        String url = config.getSupabaseUrl() + "/auth/v1/token?grant_type=password";
        JsonObject authResp = postAuth(url, payload);

        String accessToken = authResp.get("access_token").getAsString();
        String refreshToken = authResp.has("refresh_token") ? authResp.get("refresh_token").getAsString() : "";
        long expiresIn = authResp.has("expires_in") ? authResp.get("expires_in").getAsLong() : 3600L;
        JsonObject userObj = authResp.getAsJsonObject("user");
        String uid = userObj.get("id").getAsString();

        // Verify active record in public.admins
        String adminUrl = config.getSupabaseUrl() + "/rest/v1/admins?id=eq." + uid + "&select=*";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(adminUrl))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + accessToken)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw new SupabaseApiException(resp.statusCode(), "ADMIN_CHECK_FAILED",
                        "Unable to verify admin record (ensure SQL migrations are applied): " + resp.body());
            }
            JsonArray arr = GSON.fromJson(resp.body(), JsonArray.class);
            if (arr == null || arr.isEmpty()) {
                throw new SupabaseApiException(403, "ADMIN_NOT_FOUND",
                        "Account is not registered in public.admins. Run bootstrap-admin.sql in Supabase SQL Editor.");
            }
            JsonObject adminRow = arr.get(0).getAsJsonObject();
            if (!adminRow.has("active") || !adminRow.get("active").getAsBoolean()) {
                throw new SupabaseApiException(403, "ADMIN_INACTIVE", "Administrator account is inactive.");
            }

            AdminUser user = new AdminUser();
            user.setUid(uid);
            user.setEmail(userObj.has("email") ? userObj.get("email").getAsString() : email);
            user.setDisplayName(adminRow.has("display_name") ? adminRow.get("display_name").getAsString() : email);
            user.setRole(adminRow.has("role") ? adminRow.get("role").getAsString() : "fleet_manager");
            user.setActive(true);
            user.setIdToken(accessToken);
            user.setRefreshToken(refreshToken);
            user.setExpiresAtEpochSec(Instant.now().getEpochSecond() + expiresIn);
            user.setDemoMode(false);
            return user;
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "NETWORK_ERROR", "Admin verification failed: " + e.getMessage());
        }
    }

    public void sendPasswordResetEmail(String email) {
        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        postAuth(config.getSupabaseUrl() + "/auth/v1/recover", payload);
    }

    public synchronized String ensureValidAccessToken(AdminUser user) {
        if (user == null || user.isDemoMode()) return "";
        if (!user.isTokenExpired()) return user.getIdToken();

        JsonObject payload = new JsonObject();
        payload.addProperty("refresh_token", user.getRefreshToken());
        JsonObject resp = postAuth(config.getSupabaseUrl() + "/auth/v1/token?grant_type=refresh_token", payload);

        String token = resp.get("access_token").getAsString();
        String refresh = resp.has("refresh_token") ? resp.get("refresh_token").getAsString() : user.getRefreshToken();
        long expiresIn = resp.has("expires_in") ? resp.get("expires_in").getAsLong() : 3600L;
        user.setIdToken(token);
        user.setRefreshToken(refresh);
        user.setExpiresAtEpochSec(Instant.now().getEpochSecond() + expiresIn);
        return token;
    }

    private JsonObject postAuth(String url, JsonObject body) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("apikey", config.getPublishableKey())
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
            if (resp.statusCode() >= 400) {
                String msg = "Authentication failed";
                if (json != null) {
                    if (json.has("msg")) msg = json.get("msg").getAsString();
                    else if (json.has("error_description")) msg = json.get("error_description").getAsString();
                    else if (json.has("message")) msg = json.get("message").getAsString();
                }
                throw new SupabaseApiException(resp.statusCode(), "AUTH_ERROR", msg);
            }
            return json != null ? json : new JsonObject();
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "NETWORK_ERROR", "Unable to reach Supabase Auth: " + e.getMessage());
        }
    }
}
