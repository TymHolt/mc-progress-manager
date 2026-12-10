package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.modules.border.BorderControllerModule;
import com.tymholt.progressmanager.modules.border.BorderControllerModule.Keyframe;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        assertEquals("1", configPropertiesFile.getProperty("config.version"));
    }

    /**
     * Test if an existing config without a version is accepted and receives a version when saved.
     */
    @Test
    void loadsUnversionedConfigAsFormatOne() throws IOException {
        final Path path = temp.resolve("mod.properties");
        Files.writeString(path, "test.key=stored\n");
        final ValueConfigurable setting = new ValueConfigurable("test.key", "default");
        final ModConfig config = new ModConfig(path);
        config.registerConfigurable(setting);

        config.load();
        config.write();

        final Properties savedProperties = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            savedProperties.load(inputStream);
        }
        assertEquals("stored", setting.onWrite());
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
        final ValueConfigurable setting = new ValueConfigurable("test.key", "default");
        final ModConfig config = new ModConfig(path);
        config.registerConfigurable(setting);

        assertThrows(IllegalStateException.class, config::load);
        assertEquals("default", setting.onWrite());
        assertEquals(contents, Files.readString(path));
    }

    /**
     * Test if each setting registered in an array receives the value for its own key.
     */
    @Test
    void loadsValuesForAllSettingsRegisteredInAnArray() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final ValueConfigurable[] writtenSettings = new ValueConfigurable[] {
            new ValueConfigurable("test.a", "a"),
            new ValueConfigurable("test.b", "b"),
            new ValueConfigurable("test.c", "c")
        };
        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.registerConfigurables(writtenSettings);
        writtenConfig.write();

        final ValueConfigurable[] loadedSettings = new ValueConfigurable[] {
            new ValueConfigurable("test.a", "default"),
            new ValueConfigurable("test.b", "default"),
            new ValueConfigurable("test.c", "default")
        };
        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.registerConfigurables(loadedSettings);
        loadedConfig.load();

        assertEquals("a", loadedSettings[0].onWrite());
        assertEquals("b", loadedSettings[1].onWrite());
        assertEquals("c", loadedSettings[2].onWrite());
    }

    /**
     * Test if writing a registered setting preserves unregistered keys loaded from the file.
     */
    @Test
    void preservesUnregisteredPropertiesWhenWriting() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final String testKey = "test.key";
        final String unregisteredKey = "test.unregistered";

        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.registerConfigurable(new ValueConfigurable(testKey, "false"));
        writtenConfig.registerConfigurable(new ValueConfigurable(unregisteredKey, "keep"));
        writtenConfig.write();

        final ValueConfigurable loadedSetting = new ValueConfigurable(testKey, "default");
        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.registerConfigurable(loadedSetting);
        loadedConfig.load();
        loadedSetting.onLoad("true");
        loadedConfig.write();

        final Properties configPropertiesFile = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            configPropertiesFile.load(inputStream);
        }
        assertEquals("true", configPropertiesFile.getProperty(testKey));
        assertEquals("keep", configPropertiesFile.getProperty(unregisteredKey));
    }

    /**
     * Test if registering a null setting is rejected.
     */
    @Test
    void rejectsNullConfigurables() {
        final Path path = temp.resolve("mod.properties");
        final ModConfig config = new ModConfig(path);

        // Test both single registration and multi-registration
        assertThrows(NullPointerException.class, () -> config.registerConfigurable(null));
        assertThrows(NullPointerException.class, () -> config.registerConfigurables(new IConfigurable[] {null}));
    }

    /**
     * Test if keyframes with and without a message are read back in playback order.
     */
    @Test
    void loadsBorderKeyframesWrittenByAnotherConfigInstance() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final Keyframe first = new Keyframe(0, 0, 0, 4000, null);
        final Keyframe second = new Keyframe(12000, 500, -200, 2000, "The border is shrinking!");
        final Keyframe third = new Keyframe(12000, 500, -200, 1000, "Path A\\B");

        final BorderControllerModule writtenController = new BorderControllerModule();
        writtenController.addKeyframe(second);
        writtenController.addKeyframe(first);
        writtenController.addKeyframe(third);
        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.registerConfigurable(writtenController);
        writtenConfig.write();

        final BorderControllerModule loadedController = new BorderControllerModule();
        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.registerConfigurable(loadedController);
        loadedConfig.load();

        assertEquals(List.of(first, second, third), loadedController.getKeyframes());
    }

    /**
     * Test if stopping playback for shutdown preserves the scheduled time and dimension.
     */
    @Test
    void loadsScheduledBorderStartAfterShutdown() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final Identifier dimension = Identifier.parse("minecraft:the_nether");
        final Instant time = Instant.parse("2026-12-12T19:00:00Z");

        final BorderControllerModule writtenController = new BorderControllerModule();
        writtenController.scheduleStart(dimension, time);
        writtenController.stopPlayback();
        final ModConfig writtenConfig = new ModConfig(path);
        writtenConfig.registerConfigurable(writtenController.getScheduledStartConfig());
        writtenConfig.write();

        final BorderControllerModule loadedController = new BorderControllerModule();
        final ModConfig loadedConfig = new ModConfig(path);
        loadedConfig.registerConfigurable(loadedController.getScheduledStartConfig());
        loadedConfig.load();

        assertEquals(time, loadedController.getScheduledStart(dimension));
        assertNull(loadedController.getScheduledStart(Identifier.parse("minecraft:overworld")));

        writtenController.stop();
        writtenConfig.write();
        loadedConfig.load();

        assertNull(loadedController.getScheduledStart(dimension));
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
