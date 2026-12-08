package com.tymholt.progressmanager.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.modules.border.BorderController;
import com.tymholt.progressmanager.modules.border.BorderController.Keyframe;
import com.tymholt.progressmanager.modules.dimlock.Dimension;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;

import static com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg;
import static com.mojang.brigadier.arguments.DoubleArgumentType.getDouble;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;

/**
 * The command for displaying world border information and managing keyframes.
 */
public final class BorderControllerCommand {

    private static final ZoneId START_ZONE = ZoneId.of("Europe/Berlin");
    private static final DateTimeFormatter START_TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter START_DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm", Locale.ROOT).withZone(START_ZONE);

    private BorderControllerCommand() {}

    /**
     * @return The world border subcommand for {@code /mcpm}.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        final double maxCenter = WorldBorder.MAX_CENTER_COORDINATE;

        // -------------------------------------------------------------------------------------------------------------
        // /mcpm border keyframe ...
        final LiteralArgumentBuilder<CommandSourceStack> keyframeSubCmd = Commands.literal("keyframe");

        final RequiredArgumentBuilder<CommandSourceStack, Double> diameter =
                Commands.argument("diameter", doubleArg(1, WorldBorder.MAX_SIZE))
                        .executes(context -> addKeyframe(context, null))
                        .then(Commands.argument("message", greedyString())
                                .executes(context -> addKeyframe(context, getString(context, "message"))));
        final LiteralArgumentBuilder<CommandSourceStack> add = Commands.literal("add")
                .then(Commands.argument("time", TimeArgument.time(0))
                        .then(Commands.argument("x", doubleArg(-maxCenter, maxCenter))
                                .then(Commands.argument("z", doubleArg(-maxCenter, maxCenter))
                                        .then(diameter))));

        keyframeSubCmd.then(add);
        keyframeSubCmd.then(Commands.literal("list").executes(BorderControllerCommand::listKeyframes));
        keyframeSubCmd.then(Commands.literal("remove")
                .then(Commands.argument("time", TimeArgument.time(0))
                        .executes(BorderControllerCommand::removeKeyframes)));

        // -------------------------------------------------------------------------------------------------------------
        // /mcpm border start ...
        final LiteralArgumentBuilder<CommandSourceStack> startSubCmd = Commands.literal("start");
        startSubCmd.executes(context -> startPlayback(context, null))
                .then(Commands.argument("startTime", greedyString())
                        .executes(context -> startPlayback(context, getString(context, "startTime"))));

        // -------------------------------------------------------------------------------------------------------------
        // /mcpm border stop
        final LiteralArgumentBuilder<CommandSourceStack> stopSubCmd = Commands.literal("stop");
        stopSubCmd.executes(BorderControllerCommand::stopPlayback);

        // -------------------------------------------------------------------------------------------------------------
        // /mcpm border ...
        final LiteralArgumentBuilder<CommandSourceStack> borderCmd = Commands.literal("border");
        borderCmd.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER));
        borderCmd.executes(BorderControllerCommand::showBorder);
        borderCmd.then(keyframeSubCmd);
        borderCmd.then(startSubCmd);
        borderCmd.then(stopSubCmd);
        return borderCmd;
    }

    // /mcpm border
    private static int showBorder(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        final ServerLevel serverLevel = source.getLevel();
        final ResourceKey<Level> level = serverLevel.dimension();
        final WorldBorder border = serverLevel.getWorldBorder();
        final Dimension dimension = Dimension.getDimensionForLevel(level);
        final Component dimensionNameLiteral;
        if (dimension != null)
            dimensionNameLiteral = dimension.getDisplayName();
        else
            dimensionNameLiteral = Component.literal(level.identifier().toString());

        source.sendSuccess(() -> Component.literal("World border in ").append(dimensionNameLiteral)
                .append(String.format(": center X %.2f, Z %.2f, diameter %.2f blocks",
                        border.getCenterX(), border.getCenterZ(), border.getSize())), false);

        final Keyframe nextKeyframe = BorderController.INSTANCE.getNextKeyframe(serverLevel);
        if (nextKeyframe != null) {
            source.sendSuccess(() -> Component.literal(
                    "Border playback active. Next keyframe at " + nextKeyframe.timeTicks() + "t"), false);
        }

        final Instant scheduledStart = BorderController.INSTANCE.getScheduledStart(level.identifier());
        if (scheduledStart != null)
            source.sendSuccess(() -> Component.literal(scheduledStartMessage(scheduledStart)), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border start [HH:mm]
    private static int startPlayback(CommandContext<CommandSourceStack> context, String startTime) {
        final CommandSourceStack source = context.getSource();

        if (BorderController.INSTANCE.isPlaying()) {
            source.sendFailure(Component.literal("World border playback is already active"));
            return 0;
        }

        if (BorderController.INSTANCE.getKeyframes().isEmpty()) {
            source.sendFailure(Component.literal("No world border keyframes"));
            return 0;
        }

        if (startTime == null) {
            BorderController.INSTANCE.start(source.getLevel());
            source.sendSuccess(() -> Component.literal("World border playback started"), false);
        } else {
            final LocalTime time;
            try {
                time = LocalTime.parse(startTime.strip(), START_TIME_FORMAT);
            } catch (DateTimeParseException exception) {
                source.sendFailure(Component.literal("Expected time format HH:mm"));
                return 0;
            }

            final Instant scheduledStart = nextStartTime(Instant.now(), time);
            BorderController.INSTANCE.scheduleStart(source.getLevel().dimension().identifier(), scheduledStart);
            source.sendSuccess(() -> Component.literal(scheduledStartMessage(scheduledStart)), false);
            McProgressManager.getConfig().tryWriteAfterAction(context.getSource());
        }
        return Command.SINGLE_SUCCESS;
    }

    private static Instant nextStartTime(Instant now, LocalTime time) {
        for (LocalDate day = now.atZone(START_ZONE).toLocalDate(); ; day = day.plusDays(1)) {
            final LocalDateTime dateTime = day.atTime(time);
            for (ZoneOffset offset : START_ZONE.getRules().getValidOffsets(dateTime)) {
                final Instant candidate = dateTime.toInstant(offset);
                if (candidate.isAfter(now))
                    return candidate;
            }
        }
    }

    private static String scheduledStartMessage(Instant time) {
        return "World border playback scheduled for " + START_DISPLAY_FORMAT.format(time) + " (" + START_ZONE + ")";
    }

    // /mcpm border stop
    private static int stopPlayback(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        BorderController.INSTANCE.stop();
        source.sendSuccess(() -> Component.literal("World border playback and scheduled start stopped"), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe add [time] [x] [z] [diameter] [message]
    private static int addKeyframe(CommandContext<CommandSourceStack> context, String message) {
        final CommandSourceStack source = context.getSource();
        final Keyframe keyframe = new Keyframe(getInteger(context, "time"), getDouble(context, "x"),
                getDouble(context, "z"), getDouble(context, "diameter"), message);
        BorderController.INSTANCE.addKeyframe(keyframe);

        source.sendSuccess(() -> Component.literal("Added keyframe at " + keyframe.timeTicks() + "t"), false);
        McProgressManager.getConfig().tryWriteAfterAction(context.getSource());
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe remove [time]
    private static int removeKeyframes(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        final int timeTicks = getInteger(context, "time");
        BorderController.INSTANCE.removeKeyframes(timeTicks);
        source.sendSuccess(() -> Component.literal(String.format("Removed keyframe at %dt", timeTicks)), false);
        McProgressManager.getConfig().tryWriteAfterAction(context.getSource());
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe list
    private static int listKeyframes(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        final List<Keyframe> keyframes = BorderController.INSTANCE.getKeyframes();
        if (keyframes.isEmpty())
            source.sendSuccess(() -> Component.literal("No world border keyframes"), false);

        for (Keyframe keyframe : keyframes) {
            source.sendSuccess(() -> Component.literal(String.format("%dt:", keyframe.timeTicks())), false);
            source.sendSuccess(() -> Component.literal("    ")
                    .append(Component.literal(String.format("X: %s ", keyframe.x())))
                    .append(Component.literal(String.format("Z: %s ", keyframe.z())))
                    .append(Component.literal(String.format("D: %s ", keyframe.diameter()))), false);

            final String message = keyframe.message();
            if (message != null && !message.isBlank())
                source.sendSuccess(() -> Component.literal(String.format("    %s", message)), false);
        }

        return Command.SINGLE_SUCCESS;
    }
}
