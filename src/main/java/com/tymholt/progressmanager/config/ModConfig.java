package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.McProgressManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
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
    private final List<IConfigCallback> callbacks = new ArrayList<>();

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
     * Registers the given {@link IConfigCallback} in this config.
     *
     * @param callback The {@link IConfigCallback} to register. May not be {@code null}.
     */
    public void registerConfigurable(IConfigCallback callback) {
        Objects.requireNonNull(callback);
        this.callbacks.add(callback);
    }

    /**
     * Registers the given array of {@link IConfigCallback} in this config.
     *
     * @param callbacks The array of {@link IConfigCallback} to register. May not be {@code null}.
     */
    public void registerConfigurables(IConfigCallback[] callbacks) {
        for (IConfigCallback callback : callbacks)
            registerConfigurable(callback);
    }

    public String getString(String key, String fallback) {
        Objects.requireNonNull(key);
        final String value = this.properties.getProperty(key);

        if (value == null) {
            McProgressManager.logError("Tried accessing non-existing config key: " + key + " -> Fallback: " + fallback);
            return fallback;
        }

        return value;
    }

    public void setString(String key, String value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        this.properties.setProperty(key, value);
    }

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

    public void setInt(String key, int value) {
        setString(key, Integer.toString(value));
    }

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

    public void setDouble(String key, double value) {
        setString(key, Double.toString(value));
    }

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

    public void setBoolean(String key, boolean value) {
        setString(key, Boolean.toString(value));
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
        for (IConfigCallback callback : this.callbacks)
            callback.onLoad();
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

    /**
     *  Save all values to the file system.
     *
     * @throws IOException If an IO error occurs.
     */
    public void write() throws IOException {
        for (IConfigCallback callback : this.callbacks)
            callback.onWrite();

        this.properties.setProperty(VERSION_KEY, Integer.toString(CURRENT_FORMAT));

        // Config directory path exists?
        final Path directory = this.path.getParent();
        if (directory != null)
            Files.createDirectories(directory);

        try (OutputStream outputStream = Files.newOutputStream(this.path)) {
            this.properties.store(outputStream, "mc-progress-manager configuration");
        }
    }

    /**
     * Try writing this config using {@link #write()}. In case of failure, the error is logged and the given source
     * informed.
     *
     * @param source The source of the action (probably a player). Must not be {@code null}.
     */
    public void tryWriteAfterAction(CommandSourceStack source) {
        try {
            write();
        } catch (IOException exception) {
            final String errorMessage = "Exception while writing config: " + exception.getMessage();
            McProgressManager.logError(errorMessage);

            if (McProgressManager.inDebugMode())
                exception.printStackTrace();

            source.sendFailure(Component.literal(errorMessage));
        }
    }
}
