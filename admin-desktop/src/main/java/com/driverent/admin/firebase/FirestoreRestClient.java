package com.driverent.admin.firebase;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cloud Firestore REST API client supporting live Firebase and Local Emulator Suite.
 */
public class FirestoreRestClient {
    private static final Gson GSON = new Gson();
    private final HttpClient httpClient;
    private final FirebaseConfig config;
    private final FirebaseAuthClient authClient;

    public FirestoreRestClient(FirebaseConfig config, FirebaseAuthClient authClient) {
        this.config = config;
        this.authClient = authClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    private String documentsBaseUrl() {
        String host = config.isUseEmulator()
                ? String.format("http://%s:%d", config.getEmulatorHost(), config.getFirestoreEmulatorPort())
                : "https://firestore.googleapis.com";
        return String.format("%s/v1/projects/%s/databases/(default)/documents", host, config.getProjectId());
    }

    private String commitUrl() {
        return documentsBaseUrl() + ":commit";
    }

    public Map<String, Object> getDocument(String collection, String docId, AdminUser user) {
        return getDocumentWithToken(collection, docId, authClient.ensureValidIdToken(user));
    }

    public Map<String, Object> getDocumentWithToken(String collection, String docId, String idToken) {
        String url = documentsBaseUrl() + "/" + collection + "/" + encode(docId);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + idToken)
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() == 404) {
                return null;
            }
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
            JsonObject doc = GSON.fromJson(resp.body(), JsonObject.class);
            return FirestoreJsonCodec.decodeDocument(doc);
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "FIRESTORE_ERROR", "Firestore read failed: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> listCollection(String collection, AdminUser user) {
        String idToken = authClient.ensureValidIdToken(user);
        List<Map<String, Object>> all = new ArrayList<>();
        String pageToken = null;
        do {
            String url = documentsBaseUrl() + "/" + collection + "?pageSize=200"
                    + (pageToken != null ? "&pageToken=" + encode(pageToken) : "");
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + idToken)
                    .timeout(Duration.ofSeconds(20))
                    .GET()
                    .build();
            try {
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() >= 400) {
                    throw parseError(resp.statusCode(), resp.body());
                }
                JsonObject json = GSON.fromJson(resp.body(), JsonObject.class);
                if (json != null && json.has("documents") && json.get("documents").isJsonArray()) {
                    for (JsonElement el : json.getAsJsonArray("documents")) {
                        all.add(FirestoreJsonCodec.decodeDocument(el.getAsJsonObject()));
                    }
                }
                pageToken = (json != null && json.has("nextPageToken")) ? json.get("nextPageToken").getAsString() : null;
            } catch (FirebaseApiException e) {
                throw e;
            } catch (Exception e) {
                throw new FirebaseApiException(500, "FIRESTORE_ERROR", "Firestore list failed: " + e.getMessage());
            }
        } while (pageToken != null && !pageToken.isBlank());
        return all;
    }

    /**
     * Writes or updates a document using Firestore :commit with REQUEST_TIME server timestamps
     * so Security Rules (`== request.time`) pass strictly.
     */
    public void writeDocumentWithServerTimestamps(
            String collection,
            String docId,
            Map<String, Object> fieldsData,
            List<String> serverTimestampFields,
            boolean isCreate,
            AdminUser user
    ) {
        String idToken = authClient.ensureValidIdToken(user);
        String docPath = String.format("projects/%s/databases/(default)/documents/%s/%s",
                config.getProjectId(), collection, docId);

        JsonObject docObj = FirestoreJsonCodec.encodeDocumentFields(fieldsData);
        docObj.addProperty("name", docPath);

        JsonObject updateWrite = new JsonObject();
        updateWrite.add("update", docObj);

        if (!isCreate) {
            JsonObject mask = new JsonObject();
            JsonArray paths = new JsonArray();
            for (String key : fieldsData.keySet()) {
                paths.add(key);
            }
            mask.add("fieldPaths", paths);
            updateWrite.add("updateMask", mask);
        }

        if (serverTimestampFields != null && !serverTimestampFields.isEmpty()) {
            JsonArray transforms = new JsonArray();
            for (String tsField : serverTimestampFields) {
                JsonObject tf = new JsonObject();
                tf.addProperty("fieldPath", tsField);
                tf.addProperty("setToServerValue", "REQUEST_TIME");
                transforms.add(tf);
            }
            updateWrite.add("updateTransforms", transforms);
        }

        JsonObject commitBody = new JsonObject();
        JsonArray writes = new JsonArray();
        writes.add(updateWrite);
        commitBody.add("writes", writes);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(commitUrl()))
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(commitBody), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "FIRESTORE_ERROR", "Firestore write failed: " + e.getMessage());
        }
    }

    public void deleteDocument(String collection, String docId, AdminUser user) {
        String idToken = authClient.ensureValidIdToken(user);
        String url = documentsBaseUrl() + "/" + collection + "/" + encode(docId);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + idToken)
                .timeout(Duration.ofSeconds(20))
                .DELETE()
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
        } catch (FirebaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new FirebaseApiException(500, "FIRESTORE_ERROR", "Firestore delete failed: " + e.getMessage());
        }
    }

    private FirebaseApiException parseError(int status, String body) {
        try {
            JsonObject obj = GSON.fromJson(body, JsonObject.class);
            if (obj != null && obj.has("error") && obj.get("error").isJsonObject()) {
                JsonObject err = obj.getAsJsonObject("error");
                String msg = err.has("message") ? err.get("message").getAsString() : body;
                String code = err.has("status") ? err.get("status").getAsString() : "HTTP_" + status;
                return new FirebaseApiException(status, code, msg);
            }
        } catch (Exception ignored) {}
        return new FirebaseApiException(status, "HTTP_" + status, body);
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
