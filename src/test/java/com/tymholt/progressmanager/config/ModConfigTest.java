package com.tymholt.progressmanager.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the class {@link ModConfig}.
 */
class ModConfigTest {

    @TempDir
    Path temp;

    /**
     * Test if typed values can be read back from another config instance.
     */
    @Test
    void loadsTypedValuesWrittenByAnotherConfigInstance() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.setString("test.name", "border");
        writtenConfig.setInt("test.time", 12000);
        writtenConfig.setDouble("test.diameter", 2000.5);
        writtenConfig.setBoolean("test.enabled", true);
        writtenConfig.write();

        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.load();

        assertEquals("border", loadedConfig.getString("test.name", "default"));
        assertEquals(12000, loadedConfig.getInt("test.time", 0));
        assertEquals(2000.5, loadedConfig.getDouble("test.diameter", 0));
        assertTrue(loadedConfig.getBoolean("test.enabled", false));
    }

    /**
     * Test if a missing config file and directory are created with the current version.
     */
    @Test
    void createsMissingConfigWithCurrentVersion() throws IOException {
        final Path path = temp.resolve("config").resolve("mod.properties");
        final ModConfig config = new ModConfig(path);
        config.load();

        final Properties configPropertiesFile = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            configPropertiesFile.load(inputStream);
        }
        assertEquals("1", configPropertiesFile.getProperty("config.version"));
    }

    /**
     * Test if an existing config without a version is accepted and receives a version when saved.
     */
    @Test
    void loadsUnversionedConfigAsFormatOne() throws IOException {
        final Path path = temp.resolve("mod.properties");
        Files.writeString(path, "test.key=stored\n");
        final ModConfig config = new ModConfig(path);

        config.load();
        config.write();

        final Properties savedProperties = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            savedProperties.load(inputStream);
        }
        assertEquals("stored", config.getString("test.key", "default"));
        assertEquals("1", savedProperties.getProperty("config.version"));
    }

    /**
     * Test if an unsupported version is rejected before applying any config values.
     */
    @ParameterizedTest
    @ValueSource(strings = {"0", "2", "invalid", ""})
    void rejectsUnsupportedConfigVersion(String version) throws IOException {
        final Path path = temp.resolve("mod.properties");
        final String contents = "config.version=" + version + "\ntest.key=stored\n";
        Files.writeString(path, contents);
        final ModConfig config = new ModConfig(path);
        config.setString("test.key", "default");

        assertThrows(IllegalStateException.class, config::load);
        assertEquals("default", config.getString("test.key", "fallback"));
        assertEquals(contents, Files.readString(path));
    }

    /**
     * Test if updating one property preserves other properties loaded from the file.
     */
    @Test
    void preservesOtherPropertiesWhenWriting() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final String testKey = "test.key";
        final String otherKey = "test.other";

        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.setString(testKey, "false");
        writtenConfig.setString(otherKey, "keep");
        writtenConfig.write();

        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.load();
        loadedConfig.setString(testKey, "true");
        loadedConfig.write();

        final Properties configPropertiesFile = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            configPropertiesFile.load(inputStream);
        }
        assertEquals("true", configPropertiesFile.getProperty(testKey));
        assertEquals("keep", configPropertiesFile.getProperty(otherKey));
    }

    /**
     * Test if string properties reject null keys and values.
     */
    @Test
    void rejectsNullKeysAndValues() {
        final Path path = temp.resolve("mod.properties");
        final ModConfig config = new ModConfig(path);

        assertThrows(NullPointerException.class, () -> config.getString(null, "default"));
        assertThrows(NullPointerException.class, () -> config.setString(null, "value"));
        assertThrows(NullPointerException.class, () -> config.setString("test.key", null));
    }
}
