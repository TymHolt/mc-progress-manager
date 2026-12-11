package com.tymholt.progressmanager.config.util;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the class {@link ListValueHelper}.
 */
class ListValueHelperTest {

    /**
     * Test if both serialization methods join values in order using newlines.
     */
    @Test
    void serializesListAndArrayInOrder() {
        final List<String> values = List.of("first", "second", "first");
        final String expected = "first\nsecond\nfirst";

        assertEquals(expected, ListValueHelper.serialize(values));
        assertEquals(expected, ListValueHelper.serialize(values.toArray(String[]::new)));
    }

    /**
     * Test if deserialization preserves the order and duplicates.
     */
    @Test
    void deserializesValuesInOrder() {
        assertArrayEquals(new String[] {"first", "second", "first"},
                ListValueHelper.deserialize("first\nsecond\nfirst"));
    }

    /**
     * Test if a value with an embedded newline is read back as one entry.
     */
    @Test
    void roundTripsAValueWithAnEmbeddedNewline() {
        final String[] values = {"First line\nSecond line", "Next entry"};
        final String serialized = ListValueHelper.serialize(values);

        assertArrayEquals(values, ListValueHelper.deserialize(serialized));
    }

    /**
     * Test if both serialization methods reject null values.
     */
    @Test
    void rejectsNullElementsWhenSerializing() {
        assertThrows(NullPointerException.class, () -> ListValueHelper.serialize(Arrays.asList("first", null)));
        assertThrows(NullPointerException.class, () -> ListValueHelper.serialize(new String[] {"first", null}));
    }

    /**
     * Test if deserialization rejects a null input.
     */
    @Test
    void rejectsNullWhenDeserializing() {
        assertThrows(NullPointerException.class, () -> ListValueHelper.deserialize(null));
    }
}
