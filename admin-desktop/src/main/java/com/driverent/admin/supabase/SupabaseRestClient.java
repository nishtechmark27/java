package com.driverent.admin.supabase;

import com.driverent.admin.config.SupabaseConfig;
import com.driverent.admin.model.AdminUser;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * PostgREST & PostgreSQL RPC client for Supabase.
 */
public class SupabaseRestClient {
    private static final Gson GSON = new Gson();
    private static final Type LIST_MAP_TYPE = new TypeToken<List<Map<String, Object>>>() {}.getType();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final HttpClient httpClient;
    private final SupabaseConfig config;
    private final SupabaseAuthClient authClient;

    public SupabaseRestClient(SupabaseConfig config, SupabaseAuthClient authClient) {
        this.config = config;
        this.authClient = authClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public List<Map<String, Object>> selectTable(String table, String queryParams, AdminUser user) {
        String token = authClient.ensureValidAccessToken(user);
        String url = config.getSupabaseUrl() + "/rest/v1/" + table + (queryParams != null && !queryParams.isBlank() ? "?" + queryParams : "");
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + token)
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
            List<Map<String, Object>> rows = GSON.fromJson(resp.body(), LIST_MAP_TYPE);
            return rows != null ? rows : new ArrayList<>();
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "SUPABASE_ERROR", "Query failed on " + table + ": " + e.getMessage());
        }
    }

    public Map<String, Object> selectSingleById(String table, String id, AdminUser user) {
        List<Map<String, Object>> rows = selectTable(table, "id=eq." + encode(id) + "&limit=1", user);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void upsertRow(String table, Map<String, Object> data, AdminUser user) {
        String token = authClient.ensureValidAccessToken(user);
        String url = config.getSupabaseUrl() + "/rest/v1/" + table;
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(data), StandardCharsets.UTF_8))
                .build();
        sendChecked(req);
    }

    public void updateById(String table, String id, Map<String, Object> data, AdminUser user) {
        String token = authClient.ensureValidAccessToken(user);
        String url = config.getSupabaseUrl() + "/rest/v1/" + table + "?id=eq." + encode(id);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .timeout(Duration.ofSeconds(20))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(GSON.toJson(data), StandardCharsets.UTF_8))
                .build();
        sendChecked(req);
    }

    public void deleteById(String table, String id, AdminUser user) {
        String token = authClient.ensureValidAccessToken(user);
        String url = config.getSupabaseUrl() + "/rest/v1/" + table + "?id=eq." + encode(id);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + token)
                .timeout(Duration.ofSeconds(20))
                .DELETE()
                .build();
        sendChecked(req);
    }

    public Map<String, Object> callRpc(String functionName, Map<String, Object> params, AdminUser user) {
        String token = authClient.ensureValidAccessToken(user);
        String url = config.getSupabaseUrl() + "/rest/v1/rpc/" + functionName;
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", config.getPublishableKey())
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(25))
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(params), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
            if (resp.body() == null || resp.body().isBlank()) return Map.of("ok", true);
            JsonElement el = GSON.fromJson(resp.body(), JsonElement.class);
            if (el != null && el.isJsonObject()) {
                return GSON.fromJson(el, MAP_TYPE);
            }
            return Map.of("ok", true);
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "RPC_ERROR", "RPC " + functionName + " failed: " + e.getMessage());
        }
    }

    private void sendChecked(HttpRequest req) {
        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw parseError(resp.statusCode(), resp.body());
            }
        } catch (SupabaseApiException e) {
            throw e;
        } catch (Exception e) {
            throw new SupabaseApiException(500, "SUPABASE_ERROR", e.getMessage());
        }
    }

    private SupabaseApiException parseError(int status, String body) {
        try {
            JsonObject obj = GSON.fromJson(body, JsonObject.class);
            if (obj != null) {
                String msg = obj.has("message") ? obj.get("message").getAsString()
                        : obj.has("hint") ? obj.get("hint").getAsString() : body;
                String code = obj.has("code") ? obj.get("code").getAsString() : "HTTP_" + status;
                return new SupabaseApiException(status, code, msg);
            }
        } catch (Exception ignored) {}
        return new SupabaseApiException(status, "HTTP_" + status, body);
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    public static String str(Map<String, Object> m, String key) {
        if (m == null) return "";
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    public static double dbl(Map<String, Object> m, String key, double fallback) {
        if (m == null) return fallback;
        Object v = m.get(key);
        if (v instanceof Number n) return n.doubleValue();
        try { return v != null ? Double.parseDouble(String.valueOf(v)) : fallback; } catch (Exception e) { return fallback; }
    }

    public static int integer(Map<String, Object> m, String key, int fallback) {
        if (m == null) return fallback;
        Object v = m.get(key);
        if (v instanceof Number n) return n.intValue();
        try { return v != null ? Integer.parseInt(String.valueOf(v)) : fallback; } catch (Exception e) { return fallback; }
    }

    public static boolean bool(Map<String, Object> m, String key, boolean fallback) {
        if (m == null) return fallback;
        Object v = m.get(key);
        if (v instanceof Boolean b) return b;
        return v != null ? Boolean.parseBoolean(String.valueOf(v)) : fallback;
    }

    public static Instant instant(Map<String, Object> m, String key) {
        if (m == null) return null;
        Object v = m.get(key);
        if (v instanceof Instant i) return i;
        if (v instanceof String s && !s.isBlank()) {
            try { return Instant.parse(s); } catch (Exception ignored) {}
            try { return java.time.OffsetDateTime.parse(s).toInstant(); } catch (Exception ignored) {}
        }
        return null;
    }

    public static List<String> stringList(Map<String, Object> m, String key) {
        List<String> out = new ArrayList<>();
        if (m == null) return out;
        Object v = m.get(key);
        if (v instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
