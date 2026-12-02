package com.tymholt.progressmanager.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.config.BorderController;
import com.tymholt.progressmanager.config.BorderController.Keyframe;
import com.tymholt.progressmanager.config.DimensionLock;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;

import java.util.List;

import static com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg;
import static com.mojang.brigadier.arguments.DoubleArgumentType.getDouble;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;

/**
 * The command for displaying world border information and managing keyframes.
 */
public final class BorderControllerCommand {

    private BorderControllerCommand() {}

    /**
     * @return The world border subcommand for {@code /mcpm}.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> build(BorderController controller) {
        final double maxCenter = WorldBorder.MAX_CENTER_COORDINATE;

        // /mcpm border keyframe add [time] [x] [z] [diameter] [message]
        final RequiredArgumentBuilder<CommandSourceStack, Double> diameter =
                Commands.argument("diameter", doubleArg(1, WorldBorder.MAX_SIZE))
                        .executes(context -> addKeyframe(context, controller, null))
                        .then(Commands.argument("message", greedyString())
                                .executes(context -> addKeyframe(context, controller, getString(context, "message"))));
        final LiteralArgumentBuilder<CommandSourceStack> add = Commands.literal("add")
                .then(Commands.argument("time", TimeArgument.time(0))
                        .then(Commands.argument("x", doubleArg(-maxCenter, maxCenter))
                                .then(Commands.argument("z", doubleArg(-maxCenter, maxCenter))
                                        .then(diameter))));

        // /mcpm border keyframe [add/list/remove] ([...])
        final LiteralArgumentBuilder<CommandSourceStack> keyframe = Commands.literal("keyframe")
                .then(add)
                .then(Commands.literal("remove")
                        .then(Commands.argument("time", TimeArgument.time(0))
                                .executes(context -> removeKeyframes(context, controller))))
                .then(Commands.literal("list").executes(context -> listKeyframes(context, controller)));

        // /mcpm border ([...])
        return Commands.literal("border")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER))
                .executes(context -> showBorder(context, controller))
                .then(keyframe)
                .then(Commands.literal("start").executes(context -> startPlayback(context, controller)))
                .then(Commands.literal("stop").executes(context -> stopPlayback(context, controller)));
    }

    // /mcpm border
    private static int showBorder(CommandContext<CommandSourceStack> context, BorderController controller) {
        final CommandSourceStack source = context.getSource();
        final ServerLevel level = source.getLevel();
        final ResourceKey<Level> dimension = level.dimension();
        final WorldBorder border = level.getWorldBorder();

        final MutableComponent dimensionNameLiteral = Component.literal(dimension.identifier().toString());
        final MutableComponent dimensionDisplayName = dimensionNameLiteral.withStyle(DimensionLock.getTextColor(dimension));
        source.sendSuccess(() -> Component.literal("World border in ")
                .append(dimensionDisplayName)
                .append(String.format(": center X %.2f, Z %.2f, diameter %.2f blocks",
                        border.getCenterX(), border.getCenterZ(), border.getSize())), false);

        final Keyframe nextKeyframe = controller.getNextKeyframe(level);
        if (nextKeyframe != null) {
            source.sendSuccess(() -> Component.literal(
                    "Border playback active. Next keyframe at " + nextKeyframe.timeTicks() + "t"), false);
        }
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border start
    private static int startPlayback(CommandContext<CommandSourceStack> context, BorderController controller) {
        final CommandSourceStack source = context.getSource();

        if (controller.isPlaying()) {
            source.sendFailure(Component.literal("World border playback is already active"));
            return 0;
        }

        if (controller.getKeyframes().isEmpty()) {
            source.sendFailure(Component.literal("No world border keyframes"));
            return 0;
        }

        controller.start(source.getLevel());
        source.sendSuccess(() -> Component.literal("World border playback started"), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border stop
    private static int stopPlayback(CommandContext<CommandSourceStack> context, BorderController controller) {
        final CommandSourceStack source = context.getSource();
        controller.stop();
        source.sendSuccess(() -> Component.literal("World border playback stopped"), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe add [time] [x] [z] [diameter] [message]
    private static int addKeyframe(CommandContext<CommandSourceStack> context, BorderController controller,
                                   String message) {
        final CommandSourceStack source = context.getSource();
        final Keyframe keyframe = new Keyframe(getInteger(context, "time"), getDouble(context, "x"),
                getDouble(context, "z"), getDouble(context, "diameter"), message);
        controller.addKeyframe(keyframe);

        source.sendSuccess(() -> Component.literal("Added keyframe at " + keyframe.timeTicks() + "t"), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe remove [time]
    private static int removeKeyframes(CommandContext<CommandSourceStack> context, BorderController controller) {
        final CommandSourceStack source = context.getSource();
        final int timeTicks = getInteger(context, "time");
        controller.removeKeyframes(timeTicks);
        source.sendSuccess(() -> Component.literal(String.format("Removed keyframe at %dt", timeTicks)), false);
        return Command.SINGLE_SUCCESS;
    }

    // /mcpm border keyframe list
    private static int listKeyframes(CommandContext<CommandSourceStack> context, BorderController controller) {
        final CommandSourceStack source = context.getSource();
        final List<Keyframe> keyframes = controller.getKeyframes();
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
