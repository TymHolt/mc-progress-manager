package com.tymholt.progressmanager.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the class {@link ModConfig}.
 */
class ModConfigTest {

    @TempDir
    Path temp;

    /**
     * Test if the key-value-pair written by the config will also be read back.
     */
    @Test
    void loadsValueWrittenByAnotherConfigInstance() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final String testKey = "test.key";

        final ModConfig config = new ModConfig(path);
        config.registerConfigurable(new ValueConfigurable(testKey, "true"));
        config.write();

        final ValueConfigurable setting = new ValueConfigurable(testKey, "false");
        final ModConfig reader = new ModConfig(path);
        reader.registerConfigurable(setting);
        reader.load();

        assertEquals("true", setting.onWrite());
    }

    /**
     * Test if a missing config file and missing config directory will be created on config load.
     */
    @Test
    void createsMissingConfigWithRegisteredDefault() throws IOException {
        final Path path = temp.resolve("config").resolve("mod.properties");
        final ValueConfigurable setting = new ValueConfigurable("test.key", "false");
        final ModConfig config = new ModConfig(path);
        config.registerConfigurable(setting);
        config.load();

        final Properties configPropertiesFile = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            configPropertiesFile.load(inputStream);
        }
        assertEquals("false", configPropertiesFile.getProperty(setting.getConfigKey()));
    }

    private static final class ValueConfigurable implements IConfigurable {

        private final String key;
        private String value;

        ValueConfigurable(String key, String value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public String getConfigKey() {
            return this.key;
        }

        @Override
        public String onWrite() {
            return this.value;
        }

        @Override
        public void onLoad(String value) {
            this.value = value;
        }
    }
}
