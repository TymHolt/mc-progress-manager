package com.tymholt.progressmanager.config.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the class {@link EscapeHelper}.
 */
class EscapeHelperTest {

    /**
     * Test if configured characters and the escape character itself are escaped.
     */
    @Test
    void escapesConfiguredCharactersAndBackslashes() {
        final EscapeHelper helper = new EscapeHelper(new char[] {',', ':'}, '\\');

        assertEquals("Path\\: A\\\\B\\, next", helper.escape("Path: A\\B, next"));
    }

    /**
     * Test if escaping is reversed for separators and literal backslashes.
     */
    @Test
    void unescapesSeparatorsAndBackslashes() {
        final EscapeHelper helper = new EscapeHelper(new char[] {',', ':'}, '\\');

        assertEquals("Path: A\\B, next", helper.unescape("Path\\: A\\\\B\\, next"));
    }

    /**
     * Test if splitting preserves escape sequences and splits after an escaped backslash.
     */
    @Test
    void splitsAtUnescapedSeparatorsAndKeepsEscapeSequences() {
        final EscapeHelper helper = new EscapeHelper(new char[] {','}, '\\');
        final String value = "first\\,second,Path A\\\\,last";

        assertArrayEquals(new String[] {"first\\,second", "Path A\\\\", "last"}, helper.splitEscaped(value, ','));
    }
}
