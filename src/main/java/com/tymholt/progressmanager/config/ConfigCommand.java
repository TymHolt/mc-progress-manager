package com.tymholt.progressmanager.config;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.modules.dimensionlock.DimensionLockModule;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.network.chat.Component;

/**
 * The command for managing the mod configuration from within the game.
 */
public final class ConfigCommand {

    private ConfigCommand() {}

    /**
     * @return The config subcommand for {@code /mcpm}.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        final LiteralArgumentBuilder<CommandSourceStack> configCommand = Commands.literal("config");
        configCommand.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS));
        configCommand.then(Commands.literal("reload").executes(ConfigCommand::reload));
        configCommand.then(Commands.literal("debug")
                .executes(ConfigCommand::showDebugMode)
                .then(Commands.argument("enabled", BooleanArgument.bool())
                        .executes(ConfigCommand::setDebugMode)));
        configCommand.then(Commands.literal("dimensions.allowOps")
                .executes(ConfigCommand::showAllowOps)
                .then(Commands.argument("enabled", BooleanArgument.bool())
                        .executes(ConfigCommand::setAllowOps)));
        return configCommand;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        if (!McProgressManager.tryConfigLoad(source))
            return 0;

        source.sendSuccess(() -> Component.literal("Configuration reloaded"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int showDebugMode(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.literal("debug=" + McProgressManager.inDebugMode()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setDebugMode(CommandContext<CommandSourceStack> context) {
        McProgressManager.setDebugMode(BooleanArgument.getBool(context, "enabled"));
        McProgressManager.tryConfigWrite(context.getSource());
        return ConfigCommand.showDebugMode(context);
    }

    private static int showAllowOps(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() ->
                        Component.literal("dimensions.allowOps=" + DimensionLockModule.allowsOps()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setAllowOps(CommandContext<CommandSourceStack> context) {
        DimensionLockModule.setAllowOps(BooleanArgument.getBool(context, "enabled"));
        McProgressManager.tryConfigWrite(context.getSource());
        return ConfigCommand.showAllowOps(context);
    }
}
