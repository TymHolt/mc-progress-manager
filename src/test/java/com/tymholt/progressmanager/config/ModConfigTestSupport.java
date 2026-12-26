package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.McProgressManager;
import net.fabricmc.loader.impl.FabricLoaderImpl;

import java.lang.reflect.Field;
import java.nio.file.Path;

public final class ModConfigTestSupport {

    private ModConfigTestSupport() {}

    public static ModConfig createConfig(Path path) {
        return new ModConfig(path);
    }

    /**
     * Initialize mod logging with a temporary config directory when Fabric is not initialized.
     *
     * @param directory The temporary config directory.
     * @throws ReflectiveOperationException If the Fabric config directory cannot be accessed.
     */
    public static void initializeLogging(Path directory) throws ReflectiveOperationException {
        final FabricLoaderImpl loader = FabricLoaderImpl.INSTANCE;
        final Field configDir = FabricLoaderImpl.class.getDeclaredField("configDir");
        configDir.setAccessible(true);
        if (configDir.get(loader) != null)
            return;

        configDir.set(loader, directory);
        try {
            McProgressManager.getConfig();
        } finally {
            configDir.set(loader, null);
        }
    }
}
