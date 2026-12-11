package com.tymholt.progressmanager.config.util;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the class {@link MapValueHelper}.
 */
class MapValueHelperTest {

    /**
     * Test if serialization separates entries with commas and keys from values with colons.
     */
    @Test
    void serializesEntriesWithExpectedSeparators() {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("timeTicks", "12000");
        values.put("message", "The border will shrink soon");

        assertEquals("timeTicks:12000,message:The border will shrink soon", MapValueHelper.serialize(values));
    }

    /**
     * Test if deserialization recreates the mappings.
     */
    @Test
    void deserializesEntries() {
        final Map<String, String> expected = Map.of("timeTicks", "12000", "message", "The border will shrink soon");

        assertEquals(expected, MapValueHelper.deserialize("message:The border will shrink soon,timeTicks:12000"));
    }

    /**
     * Test if separators in keys and values are preserved when reading the serialized map.
     */
    @Test
    void roundTripsKeysAndValuesWithSeparators() {
        final Map<String, String> values = Map.of("border:message,1", "Warning: the border will shrink, stay inside!",
                "timeTicks", "12000");
        final String serialized = MapValueHelper.serialize(values);

        assertEquals(values, MapValueHelper.deserialize(serialized));
    }

    /**
     * Test if serialization rejects a null map or a null value.
     */
    @Test
    void rejectsNullWhenSerializing() {
        final Map<String, String> values = new HashMap<>();
        values.put("message", null);

        assertThrows(NullPointerException.class, () -> MapValueHelper.serialize(null));
        assertThrows(NullPointerException.class, () -> MapValueHelper.serialize(values));
    }

    /**
     * Test if deserialization rejects a null input.
     */
    @Test
    void rejectsNullWhenDeserializing() {
        assertThrows(NullPointerException.class, () -> MapValueHelper.deserialize(null));
    }
}
