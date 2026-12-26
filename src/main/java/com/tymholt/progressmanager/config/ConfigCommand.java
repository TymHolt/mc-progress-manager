package com.tymholt.progressmanager.config;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.game.NotificationHelper;
import com.tymholt.progressmanager.modules.dimensionlock.DimensionLockModule;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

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
        configCommand.then(Commands.literal("notifications.sound")
                .executes(ConfigCommand::showNotificationSound)
                .then(Commands.literal("none")
                        .executes(context -> ConfigCommand.setNotificationSound(context, null)))
                .then(Commands.argument("sound", IdentifierArgument.id())
                        .suggests(SuggestionProviders.serverOnly((server, context, builder) ->
                                SuggestionContext.suggestResource(BuiltInRegistries.SOUND_EVENT.keySet(), builder)))
                        .executes(context -> ConfigCommand.setNotificationSound(context,
                                IdentifierArgument.getId(context, "sound")))));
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
        return showAllowOps(context);
    }

    private static int showNotificationSound(CommandContext<CommandSourceStack> context) {
        final Holder<SoundEvent> sound = NotificationHelper.getSound();
        context.getSource().sendSuccess(() ->
                Component.literal("notifications.sound=" + (sound == null ?
                        "none" : sound.unwrapKey().orElseThrow().identifier())), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setNotificationSound(CommandContext<CommandSourceStack> context, Identifier identifier) {
        final Holder<SoundEvent> sound = identifier == null ? null :
                BuiltInRegistries.SOUND_EVENT.get(identifier).orElse(null);
        if (identifier != null && sound == null) {
            context.getSource().sendFailure(Component.literal("Unknown notification sound: " + identifier));
            return 0;
        }

        NotificationHelper.setSound(sound);
        McProgressManager.tryConfigWrite(context.getSource());
        return showNotificationSound(context);
    }
}
