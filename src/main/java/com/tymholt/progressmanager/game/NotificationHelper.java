package com.tymholt.progressmanager.game;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Helper for sending player notifications with a sound.
 */
public final class NotificationHelper {

    private NotificationHelper() {}

    /**
     * Play a notification sound for the given player.
     *
     * @param player The player to play the sound for.
     */
    public static void playPing(ServerPlayer player) {
        player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_PLING, SoundSource.UI,
                player.getX(), player.getEyeY(), player.getZ(), 1.0f, 1.0f, player.getRandom().nextLong()));
    }

    /**
     * Send a system message and play a notification sound for the given player.
     *
     * @param player  The player to notify.
     * @param message The message to send.
     */
    public static void sendNotification(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
        NotificationHelper.playPing(player);
    }

    /**
     * Broadcast a system message and play a notification sound for all online players.
     *
     * @param server  The server to broadcast on.
     * @param message The message to broadcast.
     */
    public static void broadcastNotification(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);

        for (ServerPlayer player : server.getPlayerList().getPlayers())
            NotificationHelper.playPing(player);
    }
}
