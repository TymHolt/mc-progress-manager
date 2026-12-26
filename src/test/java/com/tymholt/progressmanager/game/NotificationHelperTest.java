package com.tymholt.progressmanager.game;

import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.config.ModConfigTestSupport;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for the class {@link NotificationHelper}.
 */
class NotificationHelperTest {

    @TempDir
    Path temp;

    private Holder<SoundEvent> sound;

    @BeforeAll
    static void bootstrapMinecraft(@TempDir Path configDirectory) throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModConfigTestSupport.initializeLogging(configDirectory);
    }

    @BeforeEach
    void rememberSound() {
        this.sound = NotificationHelper.getSound();
    }

    @AfterEach
    void restoreSound() {
        NotificationHelper.setSound(this.sound);
    }

    /** Test if a registered sound is loaded from its identifier. */
    @Test
    void loadsConfiguredSound() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setString("notifications.sound", "minecraft:block.note_block.bell");
        NotificationHelper.setSound(null);

        NotificationHelper.loadFromConfig(config);

        assertSame(SoundEvents.NOTE_BLOCK_BELL, NotificationHelper.getSound());
    }

    /** Test if the value none disables the notification sound. */
    @Test
    void disablesSoundWhenConfiguredAsNone() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setString("notifications.sound", "none");
        NotificationHelper.setSound(SoundEvents.NOTE_BLOCK_PLING);

        NotificationHelper.loadFromConfig(config);

        assertNull(NotificationHelper.getSound());
    }

    /** Test if the current sound identifier is written to the config. */
    @Test
    void writesConfiguredSound() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        NotificationHelper.setSound(SoundEvents.NOTE_BLOCK_BELL);

        NotificationHelper.writeToConfig(config);

        assertEquals("minecraft:block.note_block.bell", config.getString("notifications.sound", null));
    }

    /** Test if a disabled notification sound is stored as none. */
    @Test
    void writesNoneWhenSoundIsDisabled() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        NotificationHelper.setSound(null);

        NotificationHelper.writeToConfig(config);

        assertEquals("none", config.getString("notifications.sound", null));
    }

    /** Test if malformed or unknown sound identifiers fall back to the default sound. */
    @ParameterizedTest
    @ValueSource(strings = {"invalid sound", "minecraft:unknown_notification_sound"})
    void fallsBackToDefaultSoundWhenInvalid(String identifier) {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setString("notifications.sound", identifier);
        NotificationHelper.setSound(SoundEvents.NOTE_BLOCK_BELL);

        NotificationHelper.loadFromConfig(config);

        assertSame(SoundEvents.NOTE_BLOCK_PLING, NotificationHelper.getSound());
    }

    /** Test if a missing sound setting falls back to the default sound. */
    @Test
    void fallsBackToDefaultSoundWhenMissing() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        NotificationHelper.setSound(null);

        NotificationHelper.loadFromConfig(config);

        assertSame(SoundEvents.NOTE_BLOCK_PLING, NotificationHelper.getSound());
    }
}
