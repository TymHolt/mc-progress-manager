package com.tymholt.progressmanager.modules.dimensionlock;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.modules.IModule;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Objects;

/**
 * A class for managing (un)locked dimensions.
 */
public final class DimensionLockModule implements IModule {

    private static final DimensionLockModule INSTANCE = new DimensionLockModule();
    private static final HashMap<Dimension, Boolean> LOCKS = new HashMap<>();

    /**
     * @return The singleton instance of this class.
     */
    public static DimensionLockModule getInstance() {
        return INSTANCE;
    }

    /**
     * @param dimension The {@link Dimension} to set the lock state for. Must not be {@code null}.
     * @param locked    If the given dimension should be locked or unlocked.
     */
    public static void setLocked(Dimension dimension, boolean locked) {
        Objects.requireNonNull(dimension);
        LOCKS.put(dimension, locked);
    }

    /**
     * @param dimension The {@link Dimension} to look for. Must not be {@code null}.
     * @return          {@code true} if the given dimension is locked.
     */
    public static boolean isLocked(Dimension dimension) {
        final Boolean locked = LOCKS.get(dimension);
        return locked != null && locked;
    }

    private DimensionLockModule() {}

    @Override
    public void registerCommands(LiteralArgumentBuilder<CommandSourceStack> mcpmCommand) {
        mcpmCommand.then(DimensionLockCommand.build());
    }

    @Override
    public void loadFromConfig(ModConfig config) {
        for (Dimension dimension : Dimension.values())
            setLocked(dimension, config.getBoolean(getConfigKey(dimension), false));
    }

    @Override
    public void writeToConfig(ModConfig config) {
        for (Dimension dimension : Dimension.values())
            config.setBoolean(getConfigKey(dimension), isLocked(dimension));
    }

    @Override
    public void onTick(ServerLevel level) {}

    private static String getConfigKey(Dimension dimension) {
        return "dimensions." + dimension.name() + ".locked";
    }
}
