package com.driverent.admin.firebase;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

/**
 * Authenticates administrators using Firebase Auth Identity Toolkit REST API
 * and verifies both `admin == true` custom claim and active `admins/{uid}` Firestore document.
 */
public class FirebaseAuthClient {
    private static final Gson GSON = new Gson();
    private final HttpClient httpClient;
    private final FirebaseConfig config;

    public FirebaseAuthClient(FirebaseConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    private String identityBaseUrl() {
        if (config.isUseEmulator()) {
            return String.format("http://%s:%d/identitytoolkit.googleapis.com/v1",
                    config.getEmulatorHost(), config.getAuthEmulatorPort());
        }
        return "https://identitytoolkit.googleapis.com/v1";
    }

    private String secureTokenUrl() {
        if (config.isUseEmulator()) {
            return String.format("http://%s:%d/securetoken.googleapis.com/v1/token?key=%s",
                    config.getEmulatorHost(), config.getAuthEmulatorPort(), effectiveKey());
        }
        return "https://securetoken.googleapis.com/v1/token?key=" + effectiveKey();
    }

    private String effectiveKey() {
        String key = config.getWebApiKey();
        return (key == null || key.isBlank()) ? "emulator-api-key" : key;
    }

    public AdminUser signInAndVerifyAdmin(String email, String password, FirestoreRestClient firestore) {
        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        payload.addProperty("password", password);
        payload.addProperty("returnSecureToken", true);

        String url = identityBaseUrl() + "/accounts:signInWithPassword?key=" + effectiveKey();
        JsonObject authResp = postJson(url, payload);

        String uid = authResp.get("localId").getAsString();
        String idToken = authResp.get("idToken").getAsString();
        String refreshToken = authResp.get("refreshToken").getAsString();
        long expiresIn = authResp.has("expiresIn") ? Long.parseLong(authResp.get("expiresIn").getAsString()) : 3600L;

        // Verify custom claim `admin == true` in JWT payload
        boolean hasAdminClaim = decodeAdminClaimFromJwt(idToken);

        AdminUser user = new AdminUser();
        user.setUid(uid);
        user.setEmail(authResp.has("email") ? authResp.get("email").getAsString() : email);
        user.setDisplayName(authResp.has("displayName") ? authResp.get("displayName").getAsString() : email);
        user.setIdToken(idToken);
        user.setRefreshToken(refreshToken);
        user.setExpiresAtEpochSec(Instant.now().getEpochSecond() + expiresIn);
        user.setDemoMode(false);

        if (!hasAdminClaim) {
            throw new FirebaseApiException(403, "PERMISSION_DENIED",
                    "Account lacks administrator custom claim. Run bootstrap-admin.js to grant admin access.");
        }

        // Dual verification against Firestore admins/{uid}
        Map<String, Object> adminDoc = firestore.getDocumentWithToken("admins", uid, idToken);
        if (adminDoc == null || !FirestoreJsonCodec.bool(adminDoc, "active", false)) {
            throw new FirebaseApiException(403, "ADMIN_INACTIVE",
                    "Administrator record not found or inactive in Firestore admins/" + uid);
        }

        user.setActive(true);
        user.setRole(FirestoreJsonCodec.str(adminDoc, "role"));
        String docName = FirestoreJsonCodec.str(adminDoc, "displayName");
        if (!docName.isBlank()) {
            user.setDisplayName(docName);
        }
        return user;
    }

    public void sendPasswordResetEmail(String email) {
        JsonObject payload = new JsonObject();
        payload.addProperty("requestType", "PASSWORD_RESET");
        payload.addProperty("email", email);
        String url = identityBaseUrl() + "/accounts:sendOobCode?key=" + effectiveKey();
        postJson(url, payload);
    }

    public synchronized String ensureValidIdToken(AdminUser user) {
        if (user == null || user.isDemoMode()) return "";
        if (!user.isTokenExpired()) {
            return user.getIdToken();
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("grant_type", "refresh_token");
        payload.addProperty("refresh_token", user.getRefreshToken());
        JsonObject resp = postJson(secureTokenUrl(), payload);

        String newToken = resp.get("id_token").getAsString();
        String newRefresh = resp.has("refresh_token") ? resp.get("refresh_token").getAsString() : user.getRefreshToken();
        long expiresIn = resp.has("expires_in") ? Long.parseLong(resp.get("expires_in").getAsString()) : 3600L;

        user.setIdToken(newToken);
        user.setRefreshToken(newRefresh);
        user.setExpiresAtEpochSec(Instant.now().getEpochSecond() + expiresIn);
        return newToken;
    }

    public static boolean decodeAdminClaimFromJwt(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) return false;
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            JsonObject claims = GSON.fromJson(payloadJson, JsonObject.class);
            JsonElement adminEl = claims.get("admin");
            return adminEl != null && adminEl.isJsonPrimitive() && adminEl.getAsBoolean();
        } catch (Exception e) {
            return false;
        }
    }

    private JsonObject postJson(String url, JsonObject body) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
            if (resp.statusCode() >= 400) {
                String msg = "Authentication failed";
                if (json != null && json.has("error") && json.get("error").isJsonObject()) {
                    JsonObject err = json.getAsJsonObject("error");
                    if (err.has("message")) msg = err.get("message").getAsString();
                }
                throw new FirebaseApiException(resp.statusCode(), msg, "Firebase Auth error: " + msg);
            }
            return json;
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "NETWORK_ERROR", "Unable to reach Firebase Auth: " + e.getMessage());
        }
    }
}
