package com.tymholt.progressmanager.config.util;

import com.tymholt.progressmanager.McProgressManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * This class provides utilities to (de)serialize a string-to-string map.
 */
public final class MapValueHelper {

    // TODO Values could contain ',' -> escape concept needed
    private static final char SPLITTER = ',';

    // TODO Values could contain ':' -> escape concept needed
    private static final char MAPPER = ':';

    private MapValueHelper() {}

    /**
     * Serializes a string-to-string mapping using {@link #SPLITTER} and {@link #MAPPER} into a single {@link String}.
     *
     * @param values The values to serialize. Must not be {@code null} and must not contain {@code null}.
     * @return The serialized string.
     */
    public static String serialize(Map<String, String> values) {
        Objects.requireNonNull(values);

        final StringJoiner serializedValues = new StringJoiner(Character.toString(MapValueHelper.SPLITTER));
        for (String key : values.keySet()) {
            final String value = values.get(key);
            if (value == null)
                throw new NullPointerException("Value map contains null");

            serializedValues.add(key + MapValueHelper.MAPPER + value);
        }

        return serializedValues.toString();
    }

    /**
     * Deserializes a {@link String} that contains multiple string-to-string mappings split by {@link #SPLITTER} and
     * {@link #MAPPER}.
     *
     * @param serializedValues The serialized string. Must not be {@code null}.
     * @return An array of strings.
     */
    public static Map<String, String> deserialize(String serializedValues) {
        Objects.requireNonNull(serializedValues);

        final Map<String, String> values = new HashMap<>();
        final String[] mappings =  serializedValues.split(Character.toString(MapValueHelper.SPLITTER));
        for (String mapping : mappings) {
            final String[] components = mapping.split(Character.toString(MapValueHelper.MAPPER));
            if (components.length != 2) {
                McProgressManager.logError("Deserialized mapping has too many components: " + mapping);
                continue;
            }

            values.put(components[0], components[1]);
        }

        return values;
    }
}
