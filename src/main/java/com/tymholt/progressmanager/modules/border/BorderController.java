package com.tymholt.progressmanager.modules.border;

import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.IConfigCallback;
import com.tymholt.progressmanager.config.util.ListValueHelper;
import com.tymholt.progressmanager.config.util.MapValueHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Stores world border keyframes and plays them back in one world at a time.
 */
public final class BorderController implements IConfigCallback {

    /** Represents a keyframe for the border playback */
    public record Keyframe(int timeTicks, double x, double z, double diameter, String message) {

        private static final String TIME_TICKS = "timeTicks";
        private static final String X = "x";
        private static final String Z = "z";
        private static final String DIAMETER = "diameter";
        private static final String MESSAGE = "message";

        private Map<String, String> toMap() {
            final Map<String, String> mapping = new HashMap<>();
            mapping.put(TIME_TICKS, Integer.toString(timeTicks));
            mapping.put(X, Double.toString(x));
            mapping.put(Z, Double.toString(z));
            mapping.put(DIAMETER, Double.toString(diameter));
            if (message != null)
                mapping.put(MESSAGE, message);
            return mapping;
        }

        private static Keyframe fromMap(Map<String, String> mapping) {
            final int timeTicks = Integer.parseInt(mapping.get(TIME_TICKS));
            final double x = Double.parseDouble(mapping.get(X));
            final double z = Double.parseDouble(mapping.get(Z));
            final double diameter = Double.parseDouble(mapping.get(DIAMETER));
            final String message = mapping.getOrDefault(MESSAGE, null);
            return new Keyframe(timeTicks, x, z, diameter, message);
        }
    }

    public static final BorderController INSTANCE = new BorderController();

    private final String configKey = "border.keyframes";
    private final List<Keyframe> keyframes = new ArrayList<>();
    private final ScheduledStartConfig scheduledStartConfig = new ScheduledStartConfig();
    private Playback playback;

    // Only for tests
    BorderController() {

    }

    @Override
    public void onWrite() {
        final List<String> rows = new ArrayList<>();
        for (Keyframe keyframe : this.keyframes)
            rows.add(MapValueHelper.serialize(keyframe.toMap()));

        McProgressManager.getConfig().setString(this.configKey, ListValueHelper.serialize(rows));
    }

    @Override
    public void onLoad() {
        this.keyframes.clear();

        final String[] rows = ListValueHelper.deserialize(McProgressManager.getConfig().getString(this.configKey, ""));
        for (int index = 0; index < rows.length; index++) {
            try {
                this.keyframes.add(Keyframe.fromMap(MapValueHelper.deserialize(rows[index])));
            } catch (Exception exception) {
                McProgressManager.logError("Exception loading keyframe " + (index + 1) + " of " + this.configKey + ": "
                        + exception.getMessage());
            }
        }

        this.keyframes.sort(Comparator.comparingInt(Keyframe::timeTicks));
    }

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

    /**
     * Schedule the world border start for a given time.
     *
     * @param dimension The identifier of the dimension to play back in.
     * @param time The time to start at.
     */
    public void scheduleStart(Identifier dimension, Instant time) {
        this.scheduledStartConfig.pending = new ScheduledStart(dimension, time);
    }

    /**
     * Return the scheduled start time for a given dimension. {@code null} if there is none.
     *
     * @param dimension The identifier of the dimension.
     * @return The scheduled start time for a given dimension. {@code null} if there is none.
     */
    public Instant getScheduledStart(Identifier dimension) {
        final ScheduledStart pending = this.scheduledStartConfig.pending;
        if (pending == null || !pending.dimension().equals(dimension))
            return null;

        return pending.time();
    }

    /**
     * @return The {@link IConfigCallback} for the scheduled start.
     */
    public IConfigCallback getScheduledStartConfig() {
        return this.scheduledStartConfig;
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

        this.scheduledStartConfig.pending = null;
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

    /** Stop the current playback and cancel any scheduled start. */
    public void stop() {
        this.scheduledStartConfig.pending = null;
        stopPlayback();
    }

    /** Stop active playback while preserving a pending start. */
    public void stopPlayback() {
        if (this.playback == null)
            return;

        final WorldBorder border = this.playback.level.getWorldBorder();
        border.setSize(border.getSize());
        this.playback = null;
    }

    /**
     * Start due playback and advance the sequence in the given level.
     */
    public void tick(ServerLevel level) {
        final Instant scheduledTime = getScheduledStart(level.dimension().identifier());
        if (scheduledTime != null && !Instant.now().isBefore(scheduledTime)) {
            this.scheduledStartConfig.pending = null;
            start(level);
        }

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

    private record ScheduledStart(Identifier dimension, Instant time) {}

    private static final class ScheduledStartConfig implements IConfigCallback {

        private final String configKey = "border.scheduledStart";
        private ScheduledStart pending;

        @Override
        public void onWrite() {
            final String result;
            if (this.pending == null)
                result = "";
            else
                result = this.pending.time() + "," + this.pending.dimension();

            McProgressManager.getConfig().setString(this.configKey, result);
        }

        @Override
        public void onLoad() {
            final String value = McProgressManager.getConfig().getString(this.configKey, null);
            this.pending = null;
            if (value == null || value.isBlank())
                return;

            final String[] fields = value.split(",", 2);
            final Identifier dimension = fields.length == 2 ? Identifier.tryParse(fields[1].strip()) : null;
            if (dimension != null) {
                try {
                    this.pending = new ScheduledStart(dimension, Instant.parse(fields[0].strip()));
                    return;
                } catch (DateTimeParseException ignored) {
                    // Report the invalid configuration value below.
                }
            }

            McProgressManager.logError("Invalid " + this.configKey + ": expected a UTC timestamp and dimension");
        }
    }
}
