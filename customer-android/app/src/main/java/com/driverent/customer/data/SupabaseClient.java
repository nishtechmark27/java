package com.driverent.customer.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.driverent.customer.BuildConfig;
import com.driverent.customer.DriveRentApplication;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Lightweight OkHttp + Gson client for Supabase Auth (GoTrue), PostgREST, RPCs, and Storage.
 */
public class SupabaseClient {
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();
    private static final Type LIST_MAP_TYPE = new TypeToken<List<Map<String, Object>>>() {}.getType();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private static final String PREFS = "driverent_supabase_session";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_UID = "uid";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_EXPIRES = "expires_at";

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build();

    private String accessToken = "";
    private String refreshToken = "";
    private String uid = "";
    private String email = "";
    private long expiresAtSec = 0;

    public SupabaseClient() {
        loadSession();
    }

    public String getBaseUrl() {
        return BuildConfig.SUPABASE_URL.replaceAll("/+$", "");
    }

    public String getApiKey() {
        return BuildConfig.SUPABASE_PUBLISHABLE_KEY;
    }

    public synchronized boolean isSignedIn() {
        return uid != null && !uid.isEmpty() && accessToken != null && !accessToken.isEmpty();
    }

    public synchronized String getUid() { return uid; }
    public synchronized String getEmail() { return email; }

    public synchronized void clearSession() {
        accessToken = "";
        refreshToken = "";
        uid = "";
        email = "";
        expiresAtSec = 0;
        SharedPreferences sp = prefs();
        if (sp != null) sp.edit().clear().apply();
    }

    private SharedPreferences prefs() {
        Context ctx = DriveRentApplication.getAppContext();
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    private void loadSession() {
        SharedPreferences sp = prefs();
        if (sp == null) return;
        accessToken = sp.getString(KEY_ACCESS, "");
        refreshToken = sp.getString(KEY_REFRESH, "");
        uid = sp.getString(KEY_UID, "");
        email = sp.getString(KEY_EMAIL, "");
        expiresAtSec = sp.getLong(KEY_EXPIRES, 0);
    }

    private synchronized void saveSession(String access, String refresh, String userId, String userEmail, long expiresInSec) {
        this.accessToken = access != null ? access : "";
        this.refreshToken = refresh != null ? refresh : "";
        this.uid = userId != null ? userId : "";
        this.email = userEmail != null ? userEmail : "";
        this.expiresAtSec = (System.currentTimeMillis() / 1000L) + expiresInSec;
        SharedPreferences sp = prefs();
        if (sp != null) {
            sp.edit()
                    .putString(KEY_ACCESS, this.accessToken)
                    .putString(KEY_REFRESH, this.refreshToken)
                    .putString(KEY_UID, this.uid)
                    .putString(KEY_EMAIL, this.email)
                    .putLong(KEY_EXPIRES, this.expiresAtSec)
                    .apply();
        }
    }

    public synchronized String ensureAccessToken() throws IOException {
        if (!isSignedIn()) return getApiKey();
        long nowSec = System.currentTimeMillis() / 1000L;
        if (nowSec < (expiresAtSec - 60) || refreshToken.isEmpty()) {
            return accessToken;
        }
        JsonObject body = new JsonObject();
        body.addProperty("refresh_token", refreshToken);
        JsonObject resp = postJson(getBaseUrl() + "/auth/v1/token?grant_type=refresh_token", body, null);
        String nextAccess = resp.get("access_token").getAsString();
        String nextRefresh = resp.has("refresh_token") ? resp.get("refresh_token").getAsString() : refreshToken;
        long exp = resp.has("expires_in") ? resp.get("expires_in").getAsLong() : 3600L;
        saveSession(nextAccess, nextRefresh, uid, email, exp);
        return nextAccess;
    }

    public void signIn(String email, String password) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        JsonObject resp = postJson(getBaseUrl() + "/auth/v1/token?grant_type=password", body, null);
        JsonObject userObj = resp.getAsJsonObject("user");
        saveSession(
                resp.get("access_token").getAsString(),
                resp.has("refresh_token") ? resp.get("refresh_token").getAsString() : "",
                userObj.get("id").getAsString(),
                userObj.has("email") ? userObj.get("email").getAsString() : email,
                resp.has("expires_in") ? resp.get("expires_in").getAsLong() : 3600L
        );
    }

    public void signUp(String fullName, String email, String phone, String password) throws IOException {
        JsonObject meta = new JsonObject();
        meta.addProperty("full_name", fullName);
        meta.addProperty("phone", phone != null ? phone : "+91 ");
        meta.addProperty("city", "Sullia");
        meta.addProperty("district", "Dakshina Kannada");
        meta.addProperty("state", "Karnataka");
        meta.addProperty("pin_code", "574239");

        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        body.add("data", meta);

        JsonObject resp = postJson(getBaseUrl() + "/auth/v1/signup", body, null);
        if (resp.has("access_token") && !resp.get("access_token").isJsonNull()) {
            JsonObject userObj = resp.getAsJsonObject("user");
            saveSession(
                    resp.get("access_token").getAsString(),
                    resp.has("refresh_token") ? resp.get("refresh_token").getAsString() : "",
                    userObj.get("id").getAsString(),
                    userObj.has("email") ? userObj.get("email").getAsString() : email,
                    resp.has("expires_in") ? resp.get("expires_in").getAsLong() : 3600L
            );
        } else {
            throw new IOException("Account created. Confirm your email in your inbox, then sign in.");
        }
    }

    public void recoverPassword(String email) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        postJson(getBaseUrl() + "/auth/v1/recover", body, null);
    }

    public List<Map<String, Object>> select(String table, String query) throws IOException {
        String token = ensureAccessToken();
        String url = getBaseUrl() + "/rest/v1/" + table + (query != null && !query.isEmpty() ? "?" + query : "");
        Request req = new Request.Builder()
                .url(url)
                .header("apikey", getApiKey())
                .header("Authorization", "Bearer " + token)
                .get()
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "[]";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
            List<Map<String, Object>> rows = GSON.fromJson(raw, LIST_MAP_TYPE);
            return rows != null ? rows : new ArrayList<>();
        }
    }

    public void insert(String table, Map<String, Object> data) throws IOException {
        String token = ensureAccessToken();
        Request req = new Request.Builder()
                .url(getBaseUrl() + "/rest/v1/" + table)
                .header("apikey", getApiKey())
                .header("Authorization", "Bearer " + token)
                .header("Prefer", "return=minimal")
                .post(RequestBody.create(GSON.toJson(data), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
        }
    }

    public void patch(String table, String filterQuery, Map<String, Object> data) throws IOException {
        String token = ensureAccessToken();
        Request req = new Request.Builder()
                .url(getBaseUrl() + "/rest/v1/" + table + "?" + filterQuery)
                .header("apikey", getApiKey())
                .header("Authorization", "Bearer " + token)
                .header("Prefer", "return=minimal")
                .patch(RequestBody.create(GSON.toJson(data), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
        }
    }

    public Map<String, Object> rpc(String functionName, Map<String, Object> params) throws IOException {
        String token = ensureAccessToken();
        Request req = new Request.Builder()
                .url(getBaseUrl() + "/rest/v1/rpc/" + functionName)
                .header("apikey", getApiKey())
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(GSON.toJson(params), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "{}";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
            JsonElement el = GSON.fromJson(raw, JsonElement.class);
            if (el != null && el.isJsonObject()) return GSON.fromJson(el, MAP_TYPE);
            return Map.of("ok", true);
        }
    }

    public String uploadBytes(String bucket, String objectPath, byte[] bytes, String contentType) throws IOException {
        String token = ensureAccessToken();
        String url = getBaseUrl() + "/storage/v1/object/" + bucket + "/" + objectPath;
        Request req = new Request.Builder()
                .url(url)
                .header("apikey", getApiKey())
                .header("Authorization", "Bearer " + token)
                .header("x-upsert", "true")
                .post(RequestBody.create(bytes, MediaType.get(contentType)))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
            return getBaseUrl() + "/storage/v1/object/public/" + bucket + "/" + objectPath;
        }
    }

    private JsonObject postJson(String url, JsonObject body, String bearer) throws IOException {
        Request.Builder rb = new Request.Builder()
                .url(url)
                .header("apikey", getApiKey())
                .post(RequestBody.create(GSON.toJson(body), JSON));
        if (bearer != null) rb.header("Authorization", "Bearer " + bearer);
        try (Response resp = http.newCall(rb.build()).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "{}";
            if (!resp.isSuccessful()) throw new IOException(extractError(raw));
            JsonObject obj = GSON.fromJson(raw, JsonObject.class);
            return obj != null ? obj : new JsonObject();
        }
    }

    private String extractError(String raw) {
        try {
            JsonObject obj = GSON.fromJson(raw, JsonObject.class);
            if (obj != null) {
                if (obj.has("message")) return obj.get("message").getAsString();
                if (obj.has("msg")) return obj.get("msg").getAsString();
                if (obj.has("error_description")) return obj.get("error_description").getAsString();
            }
        } catch (Exception ignored) {}
        return raw != null && !raw.isEmpty() ? raw : "Request failed";
    }
}
