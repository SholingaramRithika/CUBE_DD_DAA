package com.cubeverse.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void parsesObjectsArraysAndScalars() {
        Map<?, ?> m = (Map<?, ?>) Json.parse("{\"a\": 1, \"b\": [true, false, null], \"c\": \"x\", \"d\": -2.5}");
        assertEquals(1L, m.get("a"));
        assertEquals(3, ((List<?>) m.get("b")).size());
        assertNull(((List<?>) m.get("b")).get(2));
        assertEquals("x", m.get("c"));
        assertEquals(-2.5, (Double) m.get("d"), 1e-9);
    }

    @Test
    void decodesEscapes() {
        assertEquals("a\"b\\c\nd\u00e9", Json.parse("\"a\\\"b\\\\c\\nd\\u00e9\""));
    }

    @Test
    void roundTripsWhatItWrites() {
        Map<String, Object> obj = Json.object("name", "CUBE \"VERSE\"", "flags", new boolean[]{true, false}, "n", 7);
        String text = Json.stringify(obj);
        Map<?, ?> back = (Map<?, ?>) Json.parse(text);
        assertEquals("CUBE \"VERSE\"", back.get("name"));
        assertEquals(List.of(true, false), back.get("flags"));
        assertEquals(7L, back.get("n"));
    }

    @Test
    void rejectsMalformedInput() {
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{\"a\":}"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{\"a\":1"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("[1,2] extra"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse(""));
    }

    @Test
    void emptyContainersAreValid() {
        assertTrue(((Map<?, ?>) Json.parse("{}")).isEmpty());
        assertTrue(((List<?>) Json.parse("[]")).isEmpty());
        assertFalse(Json.stringify(Json.object()).isEmpty());
    }
}
