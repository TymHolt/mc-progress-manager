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
        boolean onPlayerTeleport(ServerPlayer player, ResourceKey<Level> level);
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
}
