package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.util.ListValueHelper;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/**
 * This mods configuration data model and handler.
 */
public final class ModConfig {

    private static final String VERSION_KEY = "config.version";
    private static final int UNVERSIONED_FORMAT = 1;
    private static final int CURRENT_FORMAT = 1;

    private final Path path;
    private Properties properties = new Properties();

    /** Only for tests (ModConfigTests.java) */
    ModConfig(Path path) {
        this.path = path;
    }

    /**
     * Initialize the configuration with the given file name.
     *
     * @param fileName The file name of the configuration file in the server configuration directory.
     */
    public ModConfig(String fileName) {
        this.path = FabricLoader.getInstance().getConfigDir().resolve(fileName);
    }

    /**
     * Initialize the configuration with the default file name {@code mc-progress-manager.properties}.
     */
    public ModConfig() {
        this("mc-progress-manager.properties");
    }

    /**
     * @param key      The key to look up the value for. Must not be {@code null}.
     * @param fallback The fallback value, if the key cannot be looked up.
     * @return         The value for the given key parsed as string or the fallback value. May be {@code null}.
     */
    public String getString(String key, String fallback) {
        Objects.requireNonNull(key);
        final String value = this.properties.getProperty(key);

        if (value == null) {
            McProgressManager.logError("Tried accessing non-existing config key: " + key + " -> Fallback: " + fallback);
            return fallback;
        }

        return value;
    }

    /**
     * Set the value for the given key.
     *
     * @param key   The key to identify the value with. Must not be {@code null}.
     * @param value The value to put. Must not be {@code null}.
     */
    public void setString(String key, String value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        this.properties.setProperty(key, value);
    }

    /**
     * @param key      The key to look up the value for. Must not be {@code null}.
     * @param fallback The fallback value, if the key cannot be looked up.
     * @return         The value for the given key parsed as int or the fallback value.
     */
    public int getInt(String key, int fallback) {
        final String fallbackString = Integer.toString(fallback);
        final String value = getString(key, fallbackString);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            McProgressManager.logError(String.format("Could not parse config integer (%s) for key: %s -> Fallback %s",
                    value, key, fallbackString));
            return fallback;
        }
    }

    /**
     * Set the value for the given key.
     *
     * @param key   The key to identify the value with. Must not be {@code null}.
     * @param value The value to put.
     */
    public void setInt(String key, int value) {
        setString(key, Integer.toString(value));
    }

    /**
     * @param key      The key to look up the value for. Must not be {@code null}.
     * @param fallback The fallback value, if the key cannot be looked up.
     * @return         The value for the given key parsed as double or the fallback value.
     */
    public double getDouble(String key, double fallback) {
        final String fallbackString = Double.toString(fallback);
        final String value = getString(key, fallbackString);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            McProgressManager.logError(String.format("Could not parse config double (%s) for key: %s -> Fallback %s",
                    value, key, fallbackString));
            return fallback;
        }
    }

    /**
     * Set the value for the given key.
     *
     * @param key   The key to identify the value with. Must not be {@code null}.
     * @param value The value to put.
     */
    public void setDouble(String key, double value) {
        setString(key, Double.toString(value));
    }

    /**
     * @param key      The key to look up the value for. Must not be {@code null}.
     * @param fallback The fallback value, if the key cannot be looked up.
     * @return         The value for the given key parsed as boolean or the fallback value.
     */
    public boolean getBoolean(String key, boolean fallback) {
        final String fallbackString = Boolean.toString(fallback);
        final String value = getString(key, fallbackString);
        try {
            return Boolean.parseBoolean(value);
        } catch (NumberFormatException exception) {
            McProgressManager.logError(String.format("Could not parse config boolean (%s) for key: %s -> Fallback %s",
                    value, key, fallbackString));
            return fallback;
        }
    }

    /**
     * Set the value for the given key.
     *
     * @param key   The key to identify the value with. Must not be {@code null}.
     * @param value The value to put.
     */
    public void setBoolean(String key, boolean value) {
        setString(key, Boolean.toString(value));
    }

    /**
     * @param key      The key to look up the value(s) for. Must not be {@code null}.
     * @param fallback The fallback value(s), if the key cannot be looked up. May be {@code null}.
     * @return         The value(s) for the given key parsed as a {@link String} {@link List} or the fallback value(s).
     */
    public List<String> getList(String key, List<String> fallback) {
        final String value = getString(key, null);
        if (value == null)
            return fallback;

        try {
            return ListValueHelper.deserialize(value);
        } catch (NumberFormatException exception) {
            McProgressManager.logError(String.format("Could not parse config list (%s) for key: %s",
                    value, key));
            return fallback;
        }
    }

    /**
     * Set the value(s) for the given key.
     *
     * @param key   The key to identify the value(s) with. Must not be {@code null}.
     * @param value The value(s) to put. Must not be {@code null}.
     */
    public void setList(String key, List<String> value) {
        setString(key, ListValueHelper.serialize(value));
    }

    /**
     * Load all values from the file system, or write the current values if the file is missing.
     *
     * @throws IOException If an IO error occurs.
     * @throws IllegalStateException If the file uses an invalid or unsupported config version.
     */
    public void load() throws IOException {
        final Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(this.path)) {
            properties.load(input);
        } catch (NoSuchFileException exception) {
            write();
            return;
        }

        checkFormatVersion(properties);
        this.properties = properties;
    }

    /**
     *  Save all values to the file system.
     *
     * @throws IOException If an IO error occurs.
     */
    public void write() throws IOException {
        this.properties.setProperty(VERSION_KEY, Integer.toString(CURRENT_FORMAT));

        // Config directory path exists?
        final Path directory = this.path.getParent();
        if (directory != null)
            Files.createDirectories(directory);

        try (OutputStream outputStream = Files.newOutputStream(this.path)) {
            this.properties.store(outputStream, "mc-progress-manager configuration");
        }
    }

    private void checkFormatVersion(Properties properties) {
        final String value = properties.getProperty(VERSION_KEY, Integer.toString(UNVERSIONED_FORMAT));
        final int version;
        try {
            version = Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Invalid " + VERSION_KEY + " in " + this.path
                    + ". Expected an integer, found '" + value + "'.", exception);
        }

        if (version != CURRENT_FORMAT)
            throw new IllegalStateException("Unsupported " + VERSION_KEY + " " + version + " in " + this.path
                    + ". This mod supports config format " + CURRENT_FORMAT + ".");
    }
}
