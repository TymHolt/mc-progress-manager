package com.tymholt.progressmanager.modules.border;

import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.config.ModConfigTestSupport;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for the class {@link BorderModule}.
 */
class BorderModuleTest {

    @TempDir
    Path temp;

    @AfterEach
    void resetBorderState() {
        clearKeyframes();
        BorderModule.stop();
    }

    /**
     * Test if removing a time removes all matching keyframes and preserves the others.
     */
    @Test
    void removesAllKeyframesAtTheRequestedTime() {
        final Keyframe first = new Keyframe(0, 0, 0, 4000, null);
        final Keyframe last = new Keyframe(24000, 750, -200, 500, null);
        BorderModule.addKeyframe(first);
        BorderModule.addKeyframe(new Keyframe(12000, 500, -200, 2000, null));
        BorderModule.addKeyframe(new Keyframe(12000, 500, -200, 1000, null));
        BorderModule.addKeyframe(last);

        BorderModule.removeKeyframes(12000);

        assertEquals(List.of(first, last), BorderModule.getKeyframes());
    }

    /**
     * Test if loading a new property replaces the current keyframes.
     */
    @Test
    void replacesExistingKeyframesWhenLoading() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setString("border.keyframes", "timeTicks:12000,x:500,z:-200,diameter:2000");
        config.setString("border.scheduledStart", "");
        BorderModule.addKeyframe(new Keyframe(0, 0, 0, 4000, null));

        BorderModule.getInstance().loadFromConfig(config);

        assertEquals(List.of(new Keyframe(12000, 500, -200, 2000, null)), BorderModule.getKeyframes());
    }

    /**
     * Test if loading unsorted rows sorts the keyframes and preserves the order of equal times.
     */
    @Test
    void sortsLoadedKeyframesAndPreservesTheOrderOfEqualTimes() {
        final String value = """
                timeTicks:12000,x:500,z:-200,diameter:2000,message:First at 12000t
                timeTicks:24000,x:750,z:-200,diameter:500
                timeTicks:0,x:0,z:0,diameter:4000
                timeTicks:12000,x:500,z:-200,diameter:1000,message:Last at 12000t
                """;
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setString("border.keyframes", value);
        config.setString("border.scheduledStart", "");

        BorderModule.getInstance().loadFromConfig(config);

        assertEquals(List.of(
                new Keyframe(0, 0, 0, 4000, null),
                new Keyframe(12000, 500, -200, 2000, "First at 12000t"),
                new Keyframe(12000, 500, -200, 1000, "Last at 12000t"),
                new Keyframe(24000, 750, -200, 500, null)
        ), BorderModule.getKeyframes());
    }

    /**
     * Test if keyframes with and without a message are read back in playback order.
     */
    @Test
    void loadsBorderKeyframesWrittenByAnotherConfigInstance() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final Keyframe first = new Keyframe(0, 0, 0, 4000, null);
        final Keyframe second = new Keyframe(12000, 500, -200, 2000, "The border is shrinking!");
        final Keyframe third = new Keyframe(12000, 500, -200, 1000, "Path A\\B");

        BorderModule.addKeyframe(second);
        BorderModule.addKeyframe(first);
        BorderModule.addKeyframe(third);
        final ModConfig writtenConfig = ModConfigTestSupport.createConfig(path);
        BorderModule.getInstance().writeToConfig(writtenConfig);
        writtenConfig.write();
        clearKeyframes();

        final ModConfig loadedConfig = ModConfigTestSupport.createConfig(path);
        loadedConfig.load();
        BorderModule.getInstance().loadFromConfig(loadedConfig);

        assertEquals(List.of(first, second, third), BorderModule.getKeyframes());
    }

    /**
     * Test if stopping active playback preserves the scheduled time and dimension when saving.
     */
    @Test
    void loadsScheduledBorderStartAfterShutdown() throws IOException {
        final Path path = temp.resolve("mod.properties");
        final Identifier dimension = Identifier.parse("minecraft:the_nether");
        final Identifier otherDimension = Identifier.parse("minecraft:overworld");
        final Instant time = Instant.parse("2026-12-12T19:00:00Z");

        BorderModule.scheduleStart(dimension, time);
        BorderModule.stopPlayback();
        final ModConfig writtenConfig = ModConfigTestSupport.createConfig(path);
        BorderModule.getInstance().writeToConfig(writtenConfig);
        writtenConfig.write();
        BorderModule.scheduleStart(otherDimension, time.plusSeconds(60));

        final ModConfig loadedConfig = ModConfigTestSupport.createConfig(path);
        loadedConfig.load();
        BorderModule.getInstance().loadFromConfig(loadedConfig);

        assertEquals(time, BorderModule.getScheduledStart(dimension));
        assertNull(BorderModule.getScheduledStart(otherDimension));
    }

    /**
     * Test if stopping the module cancels its pending launch.
     */
    @Test
    void cancelsScheduledStartWhenStopping() {
        final Identifier dimension = Identifier.parse("minecraft:the_nether");
        BorderModule.scheduleStart(dimension, Instant.parse("2026-12-12T19:00:00Z"));

        BorderModule.stop();

        assertNull(BorderModule.getScheduledStart(dimension));
    }

    private static void clearKeyframes() {
        for (Keyframe keyframe : BorderModule.getKeyframes())
            BorderModule.removeKeyframes(keyframe.timeTicks());
    }
}
