package com.tymholt.progressmanager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * This mods configuration data model and handler.
 */
public final class ModConfig {

    private final Path path;
    private final Gson gson;
    private JsonObject data = new JsonObject();

    /**
     * Initialize the configuration with the given file name.
     *
     * @param fileName The file name of the configuration file in the server configuration directory.
     */
    public ModConfig(String fileName) {
        this.gson =  new GsonBuilder().setPrettyPrinting().create();
        this.path =  FabricLoader.getInstance().getConfigDir().resolve(fileName);
    }

    /**
     * Initialize the configuration with the default file name {@code mc-progress-manager.json}.
     */
    public ModConfig() {
        this("mc-progress-manager.json");
    }

    /**
     * Load the config file into this instance.
     *
     * @throws IOException When file system errors occur.
     */
    public void load() throws IOException {
        if (Files.notExists(this.path)) {
            save();
            return;
        }

        final String jsonContent = Files.readString(this.path);
        this.data = this.gson.fromJson(jsonContent, JsonObject.class);

        if (this.data == null)
            this.data = new JsonObject();
    }

    /**
     * Write this instance into the config file.
     *
     * @throws IOException When file system errors occur.
     */
    public void save() throws IOException {
        Files.createDirectories(this.path.getParent());
        final String jsonContent = this.gson.toJson(this.data);
        Files.writeString(this.path, jsonContent);
    }
}
