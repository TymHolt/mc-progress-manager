package com.tymholt.progressmanager.config;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores world border keyframes and plays them back in one world at a time.
 */
public final class BorderController {

    public record Keyframe(int timeTicks, double x, double z, double diameter, String message) {}

    private final List<Keyframe> keyframes = new ArrayList<>();
    private Playback playback;

    /**
     * Add the given {@link Keyframe}.
     */
    public void addKeyframe(Keyframe keyframe) {
        this.keyframes.add(keyframe);
        this.keyframes.sort(Comparator.comparingInt(Keyframe::timeTicks));
    }

    /** Remove all keyframes at the given time. */
    public void removeKeyframes(int timeTicks) {
        this.keyframes.removeIf(keyframe -> keyframe.timeTicks() == timeTicks);
    }

    /**
     * @return A copy of the {@link List} that contains all {@link Keyframe}.
     */
    public List<Keyframe> getKeyframes() {
        return List.copyOf(this.keyframes);
    }

    /** @return {@code true} if a playback is running. */
    public boolean isPlaying() {
        return this.playback != null;
    }

    /** @return The next {@link Keyframe}, {@code null} if there is none. */
    public Keyframe getNextKeyframe(ServerLevel level) {
        if (this.playback == null || this.playback.level != level)
            return null;

        return this.playback.frames.get(this.playback.nextIndex);
    }

    /**
     * Start a playback in the given {@link ServerLevel}. Does nothing if a playback is already playing or if no
     * keyframes exist.
     *
     * @param level The level to start the playback in. Must not be {@code null}.
     */
    public void start(ServerLevel level) {
        if (isPlaying() || this.keyframes.isEmpty())
            return;

        final WorldBorder border = level.getWorldBorder();
        final Map<Integer, Keyframe> framesByTime = new LinkedHashMap<>();
        framesByTime.put(0, new Keyframe(0, border.getCenterX(), border.getCenterZ(), border.getSize(), null));
        for (Keyframe keyframe : this.keyframes)
            framesByTime.put(keyframe.timeTicks(), keyframe);

        final List<Keyframe> frames = List.copyOf(framesByTime.values());
        final Keyframe first = frames.getFirst();
        border.setCenter(first.x(), first.z());
        border.setSize(first.diameter());

        if (frames.size() > 1)
            this.playback = new Playback(level, frames);

        announceKeyframe(level, first);
    }

    /** Stop the current playback, if one is running */
    public void stop() {
        if (this.playback == null)
            return;

        final WorldBorder border = this.playback.level.getWorldBorder();
        border.setSize(border.getSize());
        this.playback = null;
    }

    /**
     * Start a playback in the given {@link ServerLevel}. Does nothing if a playback is already playing or if no
     * keyframes exist.
     *
     * @param level The level to start the playback in. Must not be {@code null}.
     */
    public void tick(ServerLevel level) {
        if (this.playback == null || this.playback.level != level || !level.tickRateManager().runsNormally())
            return;

        final WorldBorder border = level.getWorldBorder();
        final Keyframe from = this.playback.frames.get(this.playback.nextIndex - 1);
        final Keyframe to = this.playback.frames.get(this.playback.nextIndex);
        this.playback.elapsedTicks++;

        if (this.playback.elapsedTicks == from.timeTicks()) {
            // Start the first size transition after the world's border has ticked.
            beginSizeTransition(level, border, from, to);
            return;
        }

        if (this.playback.elapsedTicks == to.timeTicks()) {
            setCenter(border, to.x(), to.z());
            this.playback.nextIndex++;
            if (this.playback.nextIndex == this.playback.frames.size()) {
                if (border.getSize() != to.diameter())
                    border.setSize(to.diameter());
                this.playback = null;
            } else
                beginSizeTransition(level, border, to, this.playback.frames.get(this.playback.nextIndex));

            announceKeyframe(level, to);
            return;
        }

        final double progress = (double) (this.playback.elapsedTicks - from.timeTicks())
                / (to.timeTicks() - from.timeTicks());
        setCenter(border, Mth.lerp(progress, from.x(), to.x()), Mth.lerp(progress, from.z(), to.z()));
    }

    private static void setCenter(WorldBorder border, double x, double z) {
        if (border.getCenterX() != x || border.getCenterZ() != z)
            border.setCenter(x, z);
    }

    private static void beginSizeTransition(ServerLevel level, WorldBorder border, Keyframe from, Keyframe to) {
        border.lerpSizeBetween(from.diameter(), to.diameter(), to.timeTicks() - from.timeTicks(), level.getGameTime());
    }

    private static void announceKeyframe(ServerLevel level, Keyframe keyframe) {
        final String message = keyframe.message();
        if (message != null && !message.isBlank())
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }

    private static final class Playback {

        private final ServerLevel level;
        private final List<Keyframe> frames;
        private int nextIndex = 1;
        private int elapsedTicks = -1;

        Playback(ServerLevel level, List<Keyframe> frames) {
            this.level = level;
            this.frames = frames;
        }
    }
}
