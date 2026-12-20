package com.tymholt.progressmanager.config.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * This class provides utilities to (de)serialize a list of strings.
 */
public final class ListValueHelper {

    private static final char SPLITTER = '\n';
    private static final EscapeHelper ESCAPE = new EscapeHelper(new char[] {ListValueHelper.SPLITTER}, '\\');

    private ListValueHelper() {}

    /**
     * Serializes a given {@link List} of {@link String} values into a single string split by {@link #SPLITTER}. If a
     * value contains the splitter, it is not escaped.
     *
     * @param values The values to serialize. Must not be {@code null} and must not contain {@code null}.
     * @return The serialized string.
     */
    public static String serialize(List<String> values) {
        Objects.requireNonNull(values);

        final String[] array = new String[values.size()];
        int index = 0;
        for (String value : values) {
            if (value == null)
                throw new NullPointerException("Value list contains null");

            array[index++] = value;
        }

        return serialize(array);
    }

    /**
     * Serializes a given array of {@link String} values into a single string split by {@link #SPLITTER}. If a
     * value contains the splitter, it is not escaped.
     *
     * @param values The values to serialize. Must not be {@code null} and must not contain {@code null}.
     * @return The serialized string.
     */
    public static String serialize(String[] values) {
        Objects.requireNonNull(values);

        final StringJoiner serializedValues = new StringJoiner(Character.toString(ListValueHelper.SPLITTER));
        for (String value : values) {
            if (value == null)
                throw new NullPointerException("Value array contains null");

            serializedValues.add(ListValueHelper.ESCAPE.escape(value));
        }

        return serializedValues.toString();
    }

    /**
     * Deserializes a {@link String} that contains multiple values split by {@link #SPLITTER}.
     *
     * @param serializedValues The serialized string. Must not be {@code null}.
     * @return An array of strings.
     */
    public static String[] deserializeArray(String serializedValues) {
        Objects.requireNonNull(serializedValues);
        final String[] values = ListValueHelper.ESCAPE.splitEscaped(serializedValues, ListValueHelper.SPLITTER);
        for (int index = 0; index < values.length; index++)
            values[index] = ListValueHelper.ESCAPE.unescape(values[index]);
        return values;
    }

    /**
     * Deserializes a {@link String} that contains multiple values split by {@link #SPLITTER}.
     *
     * @param serializedValues The serialized string. Must not be {@code null}.
     * @return A {@link List} of strings.
     */
    public static List<String> deserialize(String serializedValues) {
        Objects.requireNonNull(serializedValues);
        final String[] values = ListValueHelper.ESCAPE.splitEscaped(serializedValues, ListValueHelper.SPLITTER);
        final List<String> result = new ArrayList<>();
        for (String value : values)
            result.add(ListValueHelper.ESCAPE.unescape(value));
        return result;
    }
}
