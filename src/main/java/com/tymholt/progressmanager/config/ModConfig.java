package com.tymholt.progressmanager.config;

import net.fabricmc.loader.api.FabricLoader;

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

    private final Path path;
    private final Properties properties = new Properties();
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
     */
    public void load() throws IOException {
        try (InputStream input = Files.newInputStream(this.path)) {
            this.properties.load(input);
        } catch (NoSuchFileException exception) {
            write();
            return;
        }

        for (IConfigurable configurable : this.configurables) {
            final String value = this.properties.getProperty(configurable.getConfigKey());
            configurable.onLoad(value);
        }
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

        // Config directory path exists?
        final Path directory = this.path.getParent();
        if (directory != null)
            Files.createDirectories(directory);

        try (OutputStream outputStream = Files.newOutputStream(this.path)) {
            this.properties.store(outputStream, "mc-progress-manager configuration");
        }
    }
}
