package com.tymholt.progressmanager.game;

import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.ModConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Helper for sending player notifications with a sound.
 */
public final class NotificationHelper {

    private static final String SOUND_CONFIG_KEY = "notifications.sound";
    private static final Holder<SoundEvent> DEFAULT_SOUND = SoundEvents.NOTE_BLOCK_PLING;
    private static Holder<SoundEvent> SOUND = DEFAULT_SOUND;

    private NotificationHelper() {}

    /**
     * @return The current notification sound, or {@code null} if disabled.
     */
    public static Holder<SoundEvent> getSound() {
        return SOUND;
    }

    /**
     * Set the notification sound played for player notifications.
     *
     * @param sound The registered sound, or {@code null} to disable the sound.
     */
    public static void setSound(Holder<SoundEvent> sound) {
        SOUND = sound;
    }

    /**
     * Load the notification sound from the config.
     *
     * @param config The config to load from.
     */
    public static void loadFromConfig(ModConfig config) {
        final String defaultSound = DEFAULT_SOUND.unwrapKey().orElseThrow().identifier().toString();
        final String value = config.getString(SOUND_CONFIG_KEY, defaultSound);

        if (value.equals("none")) {
            SOUND = null;
            return;
        }

        final Identifier identifier = Identifier.tryParse(value);
        final Holder.Reference<SoundEvent> sound = identifier == null ? null :
                BuiltInRegistries.SOUND_EVENT.get(identifier).orElse(null);
        if (sound == null) {
            McProgressManager.logError(String.format("Invalid notification sound (%s) -> Fallback: %s",
                    value, defaultSound));
            SOUND = DEFAULT_SOUND;
        } else
            SOUND = sound;
    }

    /**
     * Write the current notification sound to the config.
     *
     * @param config The config to write to.
     */
    public static void writeToConfig(ModConfig config) {
        config.setString(SOUND_CONFIG_KEY, SOUND == null ? "none" :
                SOUND.unwrapKey().orElseThrow().identifier().toString());
    }

    /**
     * Play the configured notification sound for the given player, if enabled.
     *
     * @param player The player to play the sound for.
     */
    public static void playPing(ServerPlayer player) {
        if (SOUND == null)
            return;

        player.connection.send(new ClientboundSoundPacket(SOUND, SoundSource.UI,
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
