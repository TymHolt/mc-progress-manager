package com.tymholt.progressmanager.modules.dimensionlock;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.game.Dimension;
import com.tymholt.progressmanager.game.NotificationHelper;
import com.tymholt.progressmanager.game.ServerPlayerListener;
import com.tymholt.progressmanager.modules.IModule;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Objects;

/**
 * A class for managing (un)locked dimensions.
 */
public final class DimensionLockModule implements IModule, ServerPlayerListener.IServerPlayerListener {

    private static final DimensionLockModule INSTANCE = new DimensionLockModule();
    private static final HashMap<Dimension, Boolean> LOCKS = new HashMap<>();
    private static final String ALLOW_OPS_CONFIG_KEY = "dimensions.allowOps";
    private static boolean ALLOW_OPS = false;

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

    /**
     * @return {@code true} if operators are allowed to bypass dimension locks.
     */
    public static boolean allowsOps() {
        return ALLOW_OPS;
    }

    /**
     * Allow OPs to bypass dimension locks.
     *
     * @param allowOps If operators should be allowed to bypass dimension locks.
     */
    public static void setAllowOps(boolean allowOps) {
        ALLOW_OPS = allowOps;
    }

    private DimensionLockModule() {}

    @Override
    public void init(LiteralArgumentBuilder<CommandSourceStack> mcpmCommand) {
        mcpmCommand.then(DimensionLockCommand.build());
        ServerPlayerListener.addListener(this);
    }

    @Override
    public void loadFromConfig(ModConfig config) {
        setAllowOps(config.getBoolean(ALLOW_OPS_CONFIG_KEY, false));
        for (Dimension dimension : Dimension.values())
            setLocked(dimension, config.getBoolean(getConfigKey(dimension), false));
    }

    @Override
    public void writeToConfig(ModConfig config) {
        config.setBoolean(ALLOW_OPS_CONFIG_KEY, allowsOps());
        for (Dimension dimension : Dimension.values())
            config.setBoolean(getConfigKey(dimension), isLocked(dimension));
    }

    @Override
    public void onTick(ServerLevel level) {}

    @Override
    public boolean onPlayerTeleport(ServerPlayer player, ResourceKey<Level> level) {
         final Dimension dimension = Dimension.getDimensionForLevel(level);

         if (isLockedForPlayer(dimension, player)) {
             NotificationHelper.sendNotification(player, Component.empty().append(dimension.getDisplayName())
                     .append(" is currently locked"));
             McProgressManager.logInfo(String.format("%s stopped from teleporting to %s",
                     player.getGameProfile().name(), level.identifier()));
             return false;
         }

        return true;
    }

    @Override
    public boolean onPlayerRespawn(ServerPlayer player, ServerPlayer.RespawnConfig config) {
        if (config == null) // No custom respawn point for player
            return true;

        final ResourceKey<Level> level = config.respawnData().dimension();
        final Dimension dimension = Dimension.getDimensionForLevel(level);

        if (isLockedForPlayer(dimension, player)) {
            NotificationHelper.sendNotification(player, Component.empty().append(dimension.getDisplayName())
                    .append(" is currently locked"));
            McProgressManager.logInfo(String.format("%s stopped from respawning in %s",
                    player.getGameProfile().name(), level.identifier()));
            return false;
        }

        return true;
    }

    private static boolean isLockedForPlayer(Dimension dimension, ServerPlayer player) {
        if (dimension == null || !isLocked(dimension))
            return false;

        return !allowsOps() || !player.level().getServer().getPlayerList().isOp(new NameAndId(player.getGameProfile()));
    }

    private static String getConfigKey(Dimension dimension) {
        return "dimensions." + dimension.name() + ".locked";
    }
}
