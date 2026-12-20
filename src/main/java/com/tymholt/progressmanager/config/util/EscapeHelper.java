package com.tymholt.progressmanager.config.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A utility class to help (un)escape strings.
 */
public final class EscapeHelper {

    private final char[] escapedChars;
    private final char escapeChar;

    /**
     * Initialize this helper with the given settings.
     *
     * @param escapedChars The chars that should be escaped. Must not be {@code null}.
     * @param escapeChar   The char to escape with.
     */
    public EscapeHelper(char[] escapedChars, char escapeChar) {
        Objects.requireNonNull(escapedChars);
        this.escapedChars = escapedChars;
        this.escapeChar = escapeChar;
    }

    /**
     * Escapes the given {@link String} with this helper initialized settings.
     *
     * @param value The string to escape, must not be {@code null}.
     * @return      The escaped string.
     */
    public String escape(String value) {
        Objects.requireNonNull(value);
        final StringBuilder result = new StringBuilder();

        for (int index = 0; index < value.length(); index++) {
            final char c = value.charAt(index);
            if (needsEscaping(c))
                result.append(this.escapeChar);
            result.append(c);
        }

        return result.toString();
    }

    /**
     * Unescapes the given {@link String} with this helper initialized settings.
     *
     * @param value The string to unescape, must not be {@code null}.
     * @return      The unescaped string.
     */
    public String unescape(String value) {
        Objects.requireNonNull(value);
        final StringBuilder result = new StringBuilder();
        boolean nextEscaped = false;

        for (int index = 0; index < value.length(); index++) {
            final char c = value.charAt(index);

            if (nextEscaped) {
                nextEscaped = false;
                result.append(c);
                continue;
            }

            if (c == this.escapeChar) {
                nextEscaped = true;
                continue;
            }

            result.append(c);
        }

        return result.toString();
    }

    /**
     * Splits the given {@link String} with the given char. Respects escaped chars, especially escaped splitter.
     *
     * @param value    The value to split. Must not be {@code null}.
     * @param splitter The chart to split at.
     * @return         An array containing the split substrings.
     */
    public String[] splitEscaped(String value, char splitter) {
        final List<String> elements = new ArrayList<>();
        final StringBuilder element = new StringBuilder();
        boolean nextEscaped = false;

        for (int index = 0; index < value.length(); index++) {
            final char c = value.charAt(index);

            if (nextEscaped) {
                nextEscaped = false;
                element.append(c);
                continue;
            }

            if (c == this.escapeChar) {
                nextEscaped = true;
                element.append(c);
                continue;
            }

            if (c == splitter) {
                elements.add(element.toString());
                element.setLength(0);
                continue;
            }

            element.append(c);
        }

        if (!element.isEmpty())
            elements.add(element.toString());

        final String[] result = new String[elements.size()];
        int index = 0;
        for (String string : elements)
            result[index++] = string;

        return result;
    }

    private boolean needsEscaping(char c) {
        for (char cc : this.escapedChars)
            if(cc == c)
                return true;

        return c == this.escapeChar;
    }
}
