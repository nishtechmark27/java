package com.driverent.admin.firebase;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Calls Firebase HTTPS Callable Cloud Functions (v2) with Admin ID Token.
 */
public class CloudFunctionsClient {
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();
    private final HttpClient httpClient;
    private final FirebaseConfig config;
    private final FirebaseAuthClient authClient;

    public CloudFunctionsClient(FirebaseConfig config, FirebaseAuthClient authClient) {
        this.config = config;
        this.authClient = authClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public Map<String, Object> call(String functionName, Map<String, Object> data, AdminUser user) {
        String idToken = authClient.ensureValidIdToken(user);
        String url;
        if (config.isUseEmulator()) {
            url = String.format("http://%s:%d/%s/%s/%s",
                    config.getEmulatorHost(), config.getFunctionsEmulatorPort(),
                    config.getProjectId(), config.getFunctionsRegion(), functionName);
        } else {
            url = String.format("https://%s-%s.cloudfunctions.net/%s",
                    config.getFunctionsRegion(), config.getProjectId(), functionName);
        }

        JsonObject envelope = new JsonObject();
        envelope.add("data", GSON.toJsonTree(data));

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + idToken)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(envelope), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonObject body = GSON.fromJson(resp.body(), JsonObject.class);

            if (resp.statusCode() >= 400 || (body != null && body.has("error"))) {
                String msg = resp.body();
                String code = "FUNCTION_ERROR";
                if (body != null && body.has("error") && body.get("error").isJsonObject()) {
                    JsonObject err = body.getAsJsonObject("error");
                    if (err.has("message")) msg = err.get("message").getAsString();
                    if (err.has("status")) code = err.get("status").getAsString();
                }
                throw new FirebaseApiException(resp.statusCode(), code, msg);
            }

            if (body != null && body.has("result")) {
                JsonElement resultEl = body.get("result");
                if (resultEl.isJsonObject()) {
                    return GSON.fromJson(resultEl, MAP_TYPE);
                }
            }
            return Map.of("ok", true);
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "NETWORK_ERROR", "Cloud Function call failed: " + e.getMessage());
        }
    }
}
