package com.tymholt.progressmanager.modules.border;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.config.util.ListValueHelper;
import com.tymholt.progressmanager.config.util.MapValueHelper;
import com.tymholt.progressmanager.modules.IModule;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Stores world border {@link Keyframe} and plays them back in one world at a time.
 */
public final class BorderModule implements IModule {

    private static final BorderModule INSTANCE = new BorderModule();
    private static final String KEYFRAMES_CONFIG_KEY = "border.keyframes";
    private static final List<Keyframe> KEYFRAMES = new ArrayList<>();
    private static final String SCHEDULED_START_CONFIG_KEY = "border.scheduledStart";
    private static ScheduledStart PENDING_START;
    private static Playback PLAYBACK;

    /**
     * @return The singleton instance of this class.
     */
    public static BorderModule getInstance() {
        return INSTANCE;
    }

    /**
     * Add the given {@link Keyframe}.
     */
    static void addKeyframe(Keyframe keyframe) {
        KEYFRAMES.add(keyframe);
        KEYFRAMES.sort(Comparator.comparingInt(Keyframe::timeTicks));
    }

    /** Remove all keyframes at the given time. */
    static void removeKeyframes(int timeTicks) {
        KEYFRAMES.removeIf(keyframe -> keyframe.timeTicks() == timeTicks);
    }

    /**
     * @return A copy of the {@link List} that contains all {@link Keyframe}.
     */
    static List<Keyframe> getKeyframes() {
        return List.copyOf(KEYFRAMES);
    }

    /** @return {@code true} if a playback is running. */
    static boolean isPlaying() {
        return PLAYBACK != null;
    }

    /**
     * Schedule the world border start for a given time.
     *
     * @param dimension The identifier of the dimension to play back in.
     * @param time The time to start at.
     */
    static void scheduleStart(Identifier dimension, Instant time) {
        PENDING_START = new ScheduledStart(dimension, time);
    }

    /**
     * Return the scheduled start time for a given dimension. {@code null} if there is none.
     *
     * @param dimension The identifier of the dimension.
     * @return The scheduled start time for a given dimension. {@code null} if there is none.
     */
    static Instant getScheduledStart(Identifier dimension) {
        if (PENDING_START == null || !PENDING_START.dimension().equals(dimension))
            return null;

        return PENDING_START.time();
    }

    /** @return The next {@link Keyframe}, {@code null} if there is none. */
    static Keyframe getNextKeyframe(ServerLevel level) {
        if (PLAYBACK == null || PLAYBACK.level != level)
            return null;

        return PLAYBACK.frames.get(PLAYBACK.nextIndex);
    }

    /**
     * Start a playback in the given {@link ServerLevel}. Does nothing if a playback is already playing or if no
     * keyframes exist.
     *
     * @param level The level to start the playback in. Must not be {@code null}.
     */
    static void start(ServerLevel level) {
        if (isPlaying() || KEYFRAMES.isEmpty())
            return;

        final WorldBorder border = level.getWorldBorder();
        final Map<Integer, Keyframe> framesByTime = new LinkedHashMap<>();
        framesByTime.put(0, new Keyframe(0, border.getCenterX(), border.getCenterZ(), border.getSize(), null));
        for (Keyframe keyframe : KEYFRAMES)
            framesByTime.put(keyframe.timeTicks(), keyframe);

        final List<Keyframe> frames = List.copyOf(framesByTime.values());
        final Keyframe first = frames.getFirst();
        border.setCenter(first.x(), first.z());
        border.setSize(first.diameter());

        if (frames.size() > 1)
            PLAYBACK = new Playback(level, frames);

        announceKeyframe(level, first);
    }

    /** Stop the current playback and cancel any scheduled start. */
    static void stop() {
        stopPlayback();
    }

    /** Stop active playback while preserving a pending start. */
    static void stopPlayback() {
        if (PLAYBACK == null)
            return;

        final WorldBorder border = PLAYBACK.level.getWorldBorder();
        border.setSize(border.getSize());
        PLAYBACK = null;
    }

    /**
     * Start due playback and advance the sequence in the given level.
     */
    static void tick(ServerLevel level) {
        final Instant scheduledTime = getScheduledStart(level.dimension().identifier());
        if (scheduledTime != null && !Instant.now().isBefore(scheduledTime))
            start(level);

        if (PLAYBACK == null || PLAYBACK.level != level || !level.tickRateManager().runsNormally())
            return;

        final WorldBorder border = level.getWorldBorder();
        final Keyframe from = PLAYBACK.frames.get(PLAYBACK.nextIndex - 1);
        final Keyframe to = PLAYBACK.frames.get(PLAYBACK.nextIndex);
        PLAYBACK.elapsedTicks++;

        if (PLAYBACK.elapsedTicks == from.timeTicks()) {
            // Start the first size transition after the world's border has ticked.
            beginSizeTransition(level, border, from, to);
            return;
        }

        if (PLAYBACK.elapsedTicks == to.timeTicks()) {
            setCenter(border, to.x(), to.z());
            PLAYBACK.nextIndex++;
            if (PLAYBACK.nextIndex == PLAYBACK.frames.size()) {
                if (border.getSize() != to.diameter())
                    border.setSize(to.diameter());
                PLAYBACK = null;
            } else
                beginSizeTransition(level, border, to, PLAYBACK.frames.get(PLAYBACK.nextIndex));

            announceKeyframe(level, to);
            return;
        }

        final double progress = (double) (PLAYBACK.elapsedTicks - from.timeTicks())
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

    // Package visibility for tests
    BorderModule() {}

    @Override
    public void registerCommands(LiteralArgumentBuilder<CommandSourceStack> mcpmCommand) {
        mcpmCommand.then(BorderCommand.build());
    }

    @Override
    public void loadFromConfig(ModConfig config) {
        /* ---------- Load keyframes ---------- */
        KEYFRAMES.clear();

        final String[] rows = ListValueHelper.deserialize(config.getString(KEYFRAMES_CONFIG_KEY, ""));
        for (int index = 0; index < rows.length; index++) {
            try {
                KEYFRAMES.add(Keyframe.fromMap(MapValueHelper.deserialize(rows[index])));
            } catch (Exception exception) {
                McProgressManager.logError("Exception loading keyframe " + (index + 1) + " of " + KEYFRAMES_CONFIG_KEY
                        + ": " + exception.getMessage());
            }
        }

        KEYFRAMES.sort(Comparator.comparingInt(Keyframe::timeTicks));

        /* ---------- Load scheduled start ---------- */

        final String value = McProgressManager.getConfig().getString(SCHEDULED_START_CONFIG_KEY, null);
        PENDING_START = null;
        if (value == null || value.isBlank())
            return; // TODO Returns are bad in this function! Okay for now, as long nothing more is added below to load

        final String[] fields = value.split(",", 2); // TODO Manually parsed fields? We have helpers for that!
        final Identifier dimension = fields.length == 2 ? Identifier.tryParse(fields[1].strip()) : null;
        if (dimension != null) {
            try {
                PENDING_START = new ScheduledStart(dimension, Instant.parse(fields[0].strip()));
                return; // TODO Bad return again
            } catch (DateTimeParseException ignored) {
                // Report the invalid configuration value below.
            }
        }

        McProgressManager.logError("Invalid " + SCHEDULED_START_CONFIG_KEY + ": expected a UTC timestamp and dimension");
    }

    @Override
    public void writeToConfig(ModConfig config) {
        /* ---------- Save keyframes ---------- */
        final List<String> rows = new ArrayList<>();
        for (Keyframe keyframe : KEYFRAMES)
            rows.add(MapValueHelper.serialize(keyframe.toMap()));

        McProgressManager.getConfig().setString(KEYFRAMES_CONFIG_KEY, ListValueHelper.serialize(rows));

        /* ---------- Load scheduled start ---------- */

        final String result;
        if (PENDING_START == null)
            result = "";
        else
            result = PENDING_START.time() + "," + PENDING_START.dimension();

        McProgressManager.getConfig().setString(SCHEDULED_START_CONFIG_KEY, result);
    }

    @Override
    public void onTick(ServerLevel level) {
        tick(level);
    }
}
