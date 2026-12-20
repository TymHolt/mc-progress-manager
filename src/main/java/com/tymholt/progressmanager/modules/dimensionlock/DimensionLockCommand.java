package com.tymholt.progressmanager.modules.dimensionlock;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.game.Dimension;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.permissions.Permissions;

/**
 * The command class for controlling the progress modifiers.
 */
final class DimensionLockCommand {

    // Package visibility for tests
    DimensionLockCommand() {}

    /**
     * @return The dimension lock subcommand for {@code /mcpm}.
     */
    static LiteralArgumentBuilder<CommandSourceStack> build() {
        final LiteralArgumentBuilder<CommandSourceStack> dimlockCommand = Commands.literal("dimlock");
        dimlockCommand.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER));
        dimlockCommand.then(Commands.literal("status").executes(DimensionLockCommand::showStatus));

        final LiteralArgumentBuilder<CommandSourceStack> lockSubCommand = Commands.literal("lock");
        for (Dimension dimension : Dimension.values()) {
            final String name = dimension.name().toLowerCase();
            final LiteralArgumentBuilder<CommandSourceStack> dimensionLiteral = Commands.literal(name);
            dimensionLiteral.executes(context -> setLockState(context, dimension, true));
            lockSubCommand.then(dimensionLiteral);
        }
        dimlockCommand.then(lockSubCommand);

        final LiteralArgumentBuilder<CommandSourceStack> unlockSubCommand = Commands.literal("unlock");
        for (Dimension dimension : Dimension.values()) {
            final String name = dimension.name().toLowerCase();
            final LiteralArgumentBuilder<CommandSourceStack> dimensionLiteral = Commands.literal(name);
            dimensionLiteral.executes(context -> setLockState(context, dimension, false));
            unlockSubCommand.then(dimensionLiteral);
        }
        dimlockCommand.then(unlockSubCommand);

        return dimlockCommand;
    }

    private static int showStatus(CommandContext<CommandSourceStack> context) {
        for (Dimension dimension : Dimension.values()) {
            final boolean locked = DimensionLockModule.isLocked(dimension);
            context.getSource().sendSuccess(() -> getStatusMessageComponent(dimension, locked), false);
        }

        return Command.SINGLE_SUCCESS;
    }

    private static int setLockState(CommandContext<CommandSourceStack> context, Dimension dimension, boolean locked) {
        DimensionLockModule.setLocked(dimension, locked);
        context.getSource().sendSuccess(() -> getStatusMessageComponent(dimension, locked), false);
        McProgressManager.tryConfigWrite(context.getSource());
        return Command.SINGLE_SUCCESS;
    }

    private static MutableComponent getStatusMessageComponent(Dimension dimension, boolean locked) {
        final Component displayName = dimension.getDisplayName();
        final MutableComponent messageComponent = Component.empty().append(displayName).append(" is ");
        final Component stateComponent = locked
                ? Component.literal("LOCKED").withStyle(ChatFormatting.RED)
                : Component.literal("UNLOCKED").withStyle(ChatFormatting.GREEN);
        return messageComponent.append(stateComponent);
    }
}
