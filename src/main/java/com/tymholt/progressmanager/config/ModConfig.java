package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.McProgressManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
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
    private final List<IConfigurable> configurables = new ArrayList<>();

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
     * Registers the given {@link IConfigurable} in this config.
     *
     * @param configurable The {@link IConfigurable} to register. May not be {@code null}.
     */
    public void registerConfigurable(IConfigurable configurable) {
        Objects.requireNonNull(configurable);
        this.configurables.add(configurable);
    }

    /**
     * Registers the given array of {@link IConfigurable} in this config.
     *
     * @param configurables The array of {@link IConfigurable} to register. May not be {@code null}.
     */
    public void registerConfigurables(IConfigurable[] configurables) {
        for (IConfigurable configurable : configurables)
            registerConfigurable(configurable);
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
        for (IConfigurable configurable : this.configurables) {
            final String value = this.properties.getProperty(configurable.getConfigKey());
            configurable.onLoad(value);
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

    /**
     *  Save all values to the file system.
     *
     * @throws IOException If an IO error occurs.
     */
    public void write() throws IOException {
        for (IConfigurable configurable : this.configurables) {
            final String value = configurable.onWrite();
            this.properties.setProperty(configurable.getConfigKey(), value);
        }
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
