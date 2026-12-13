package com.driverent.admin;

import com.driverent.admin.firebase.FirestoreJsonCodec;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FirestoreJsonCodecTest {

    @Test
    void roundTripEncodesAndDecodesAllSupportedTypes() {
        Instant now = Instant.parse("2026-07-15T10:30:00Z");
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("title", "2025 Tesla Model 3");
        input.put("seats", 5);
        input.put("dailyRate", 98.5);
        input.put("archived", false);
        input.put("createdAt", now);
        input.put("features", List.of("Autopilot", "CarPlay"));
        input.put("meta", Map.of("hub", "Downtown", "tier", 2));

        JsonObject doc = FirestoreJsonCodec.encodeDocumentFields(input);
        doc.addProperty("name", "projects/driverent/databases/(default)/documents/vehicles/veh-1");

        Map<String, Object> decoded = FirestoreJsonCodec.decodeDocument(doc);
        assertEquals("veh-1", decoded.get("_docId"));
        assertEquals("2025 Tesla Model 3", FirestoreJsonCodec.str(decoded, "title"));
        assertEquals(5, FirestoreJsonCodec.integer(decoded, "seats", 0));
        assertEquals(98.5, FirestoreJsonCodec.dbl(decoded, "dailyRate", 0), 0.001);
        assertFalse(FirestoreJsonCodec.bool(decoded, "archived", true));
        assertEquals(now, FirestoreJsonCodec.instant(decoded, "createdAt"));
        assertEquals(List.of("Autopilot", "CarPlay"), FirestoreJsonCodec.stringList(decoded, "features"));

        @SuppressWarnings("unchecked")
        Map<String, Object> meta = (Map<String, Object>) decoded.get("meta");
        assertEquals("Downtown", meta.get("hub"));
        assertEquals(2L, meta.get("tier"));
    }
}
