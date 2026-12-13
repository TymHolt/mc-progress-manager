package com.tymholt.progressmanager.config;

import java.nio.file.Path;

public final class ModConfigTestSupport {

    private ModConfigTestSupport() {}

    public static ModConfig createConfig(Path path) {
        return new ModConfig(path);
    }
}
