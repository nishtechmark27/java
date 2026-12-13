package com.driverent.admin.firebase;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts between Firestore REST API JSON Value objects and plain Java Maps/Lists/Primitives.
 */
public final class FirestoreJsonCodec {

    private FirestoreJsonCodec() {}

    public static String extractDocumentId(JsonObject document) {
        if (document == null || !document.has("name")) return "";
        String fullName = document.get("name").getAsString();
        int idx = fullName.lastIndexOf('/');
        return idx >= 0 ? fullName.substring(idx + 1) : fullName;
    }

    public static Map<String, Object> decodeDocument(JsonObject document) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (document == null) return result;
        String id = extractDocumentId(document);
        if (!id.isEmpty()) {
            result.put("_docId", id);
        }
        if (document.has("fields") && document.get("fields").isJsonObject()) {
            JsonObject fields = document.getAsJsonObject("fields");
            for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
                result.put(entry.getKey(), decodeValue(entry.getValue()));
            }
        }
        return result;
    }

    public static Object decodeValue(JsonElement el) {
        if (el == null || !el.isJsonObject()) return null;
        JsonObject obj = el.getAsJsonObject();
        if (obj.has("nullValue")) return null;
        if (obj.has("stringValue")) return obj.get("stringValue").getAsString();
        if (obj.has("booleanValue")) return obj.get("booleanValue").getAsBoolean();
        if (obj.has("integerValue")) return Long.parseLong(obj.get("integerValue").getAsString());
        if (obj.has("doubleValue")) return obj.get("doubleValue").getAsDouble();
        if (obj.has("timestampValue")) return Instant.parse(obj.get("timestampValue").getAsString());
        if (obj.has("referenceValue")) return obj.get("referenceValue").getAsString();
        if (obj.has("arrayValue")) {
            List<Object> list = new ArrayList<>();
            JsonObject arrObj = obj.getAsJsonObject("arrayValue");
            if (arrObj.has("values") && arrObj.get("values").isJsonArray()) {
                for (JsonElement item : arrObj.getAsJsonArray("values")) {
                    list.add(decodeValue(item));
                }
            }
            return list;
        }
        if (obj.has("mapValue")) {
            Map<String, Object> map = new LinkedHashMap<>();
            JsonObject mapObj = obj.getAsJsonObject("mapValue");
            if (mapObj.has("fields") && mapObj.get("fields").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : mapObj.getAsJsonObject("fields").entrySet()) {
                    map.put(entry.getKey(), decodeValue(entry.getValue()));
                }
            }
            return map;
        }
        return null;
    }

    public static JsonObject encodeDocumentFields(Map<String, Object> data) {
        JsonObject fields = new JsonObject();
        if (data != null) {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                fields.add(entry.getKey(), encodeValue(entry.getValue()));
            }
        }
        JsonObject doc = new JsonObject();
        doc.add("fields", fields);
        return doc;
    }

    public static JsonObject encodeValue(Object value) {
        JsonObject obj = new JsonObject();
        if (value == null) {
            obj.add("nullValue", JsonNull.INSTANCE);
        } else if (value instanceof String s) {
            obj.addProperty("stringValue", s);
        } else if (value instanceof Boolean b) {
            obj.addProperty("booleanValue", b);
        } else if (value instanceof Integer i) {
            obj.addProperty("integerValue", i.toString());
        } else if (value instanceof Long l) {
            obj.addProperty("integerValue", l.toString());
        } else if (value instanceof Double d) {
            obj.addProperty("doubleValue", d);
        } else if (value instanceof Float f) {
            obj.addProperty("doubleValue", f.doubleValue());
        } else if (value instanceof Number n) {
            obj.addProperty("doubleValue", n.doubleValue());
        } else if (value instanceof Instant inst) {
            obj.addProperty("timestampValue", inst.toString());
        } else if (value instanceof List<?> list) {
            JsonObject arrObj = new JsonObject();
            JsonArray arr = new JsonArray();
            for (Object item : list) {
                arr.add(encodeValue(item));
            }
            arrObj.add("values", arr);
            obj.add("arrayValue", arrObj);
        } else if (value instanceof Map<?, ?> map) {
            JsonObject mapObj = new JsonObject();
            JsonObject fields = new JsonObject();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                fields.add(String.valueOf(entry.getKey()), encodeValue(entry.getValue()));
            }
            mapObj.add("fields", fields);
            obj.add("mapValue", mapObj);
        } else {
            obj.addProperty("stringValue", String.valueOf(value));
        }
        return obj;
    }

    public static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    public static double dbl(Map<String, Object> m, String key, double fallback) {
        Object v = m.get(key);
        if (v instanceof Number n) return n.doubleValue();
        try {
            return v != null ? Double.parseDouble(String.valueOf(v)) : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static int integer(Map<String, Object> m, String key, int fallback) {
        Object v = m.get(key);
        if (v instanceof Number n) return n.intValue();
        try {
            return v != null ? Integer.parseInt(String.valueOf(v)) : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static boolean bool(Map<String, Object> m, String key, boolean fallback) {
        Object v = m.get(key);
        if (v instanceof Boolean b) return b;
        return v != null ? Boolean.parseBoolean(String.valueOf(v)) : fallback;
    }

    public static Instant instant(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v instanceof Instant i) return i;
        if (v instanceof String s && !s.isBlank()) {
            try { return Instant.parse(s); } catch (Exception ignored) {}
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static List<String> stringList(Map<String, Object> m, String key) {
        Object v = m.get(key);
        List<String> out = new ArrayList<>();
        if (v instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
