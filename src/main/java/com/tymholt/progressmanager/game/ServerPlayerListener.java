package com.tymholt.progressmanager.game;

import com.tymholt.progressmanager.McProgressManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Handler for managing listeners for server player events.
 */
public final class ServerPlayerListener {

    public interface IServerPlayerListener {

        /**
         * Called when a player is teleported.
         *
         * @param player The teleported player.
         * @param level  The level teleporting to.
         * @return {@code false} if the event should be canceled, {@code true} if the event should proceed.
         */
        default boolean onPlayerTeleport(ServerPlayer player, ResourceKey<Level> level) {
            return true;
        }

        /**
         * Called before a player respawns.
         *
         * @param player The respawning player.
         * @param config The personal respawn configuration. May be {@code null}.
         * @return {@code false} to deny the personal respawn point, {@code true} to allow it.
         */
        default boolean onPlayerRespawn(ServerPlayer player, ServerPlayer.RespawnConfig config) {
            return true;
        }
    }

    private static final List<IServerPlayerListener> LISTENERS = new ArrayList<>();

    /**
     * Add a given listener to receive events.
     *
     * @param listener The listener to add, must not be {@code null}.
     */
    public static void addListener(IServerPlayerListener listener) {
        Objects.requireNonNull(listener);
        if (!LISTENERS.contains(listener))
            LISTENERS.add(listener);
    }

    /**
     * Remove a listener from receiving events.
     *
     * @param listener The listener to remove.
     */
    public static void removeListener(IServerPlayerListener listener) {
        LISTENERS.remove(listener);
    }

    /**
     * Called when a player is teleported. This should only be called by the correct mixin.
     *
     * @param player The teleported player.
     * @param level  The level teleporting to.
     * @return {@code false} if the event should be canceled, {@code true} if the event should proceed.
     */
    public static boolean onPlayerTeleport(ServerPlayer player, ResourceKey<Level> level) {
        boolean result = true;
        for (IServerPlayerListener listener : LISTENERS) {
            try {
                result &= listener.onPlayerTeleport(player, level);
            } catch (Exception exception) {
                McProgressManager.logError("Exception in onPlayerTeleport() listener");
                exception.printStackTrace();
            }
        }
        return result;
    }

    /**
     * Called before a player respawns. This should only be called by the correct mixin.
     *
     * @param player The respawning player.
     * @param config The personal respawn configuration. May be {@code null}.
     * @return {@code false} to deny the personal respawn point, {@code true} to allow it.
     */
    public static boolean onPlayerRespawn(ServerPlayer player, ServerPlayer.RespawnConfig config) {
        boolean result = true;
        for (IServerPlayerListener listener : LISTENERS) {
            try {
                result &= listener.onPlayerRespawn(player, config);
            } catch (Exception exception) {
                McProgressManager.logError("Exception in onPlayerRespawn() listener");
                exception.printStackTrace();
            }
        }
        return result;
    }
}
