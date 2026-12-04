package com.tymholt.progressmanager.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.DimensionLock;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.permissions.Permissions;

/**
 * The command class for controlling the progress modifiers.
 */
public final class DimensionLockCommand {

    private DimensionLockCommand() {}

    /**
     * @return The dimension lock subcommand for {@code /mcpm}.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        final LiteralArgumentBuilder<CommandSourceStack> dimlockCommand = Commands.literal("dimlock");
        dimlockCommand.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER));
        dimlockCommand.then(Commands.literal("status").executes(DimensionLockCommand::showStatus));

        final LiteralArgumentBuilder<CommandSourceStack> lockSubCommand = Commands.literal("lock");
        for (DimensionLock dimensionLock : DimensionLock.values()) {
            final String name = dimensionLock.name().toLowerCase();
            final LiteralArgumentBuilder<CommandSourceStack> dimensionLiteral = Commands.literal(name);
            dimensionLiteral.executes(context -> setLockState(context, dimensionLock, true));
            lockSubCommand.then(dimensionLiteral);
        }
        dimlockCommand.then(lockSubCommand);

        final LiteralArgumentBuilder<CommandSourceStack> unlockSubCommand = Commands.literal("unlock");
        for (DimensionLock dimensionLock : DimensionLock.values()) {
            final String name = dimensionLock.name().toLowerCase();
            final LiteralArgumentBuilder<CommandSourceStack> dimensionLiteral = Commands.literal(name);
            dimensionLiteral.executes(context -> setLockState(context, dimensionLock, false));
            unlockSubCommand.then(dimensionLiteral);
        }
        dimlockCommand.then(unlockSubCommand);

        return dimlockCommand;
    }

    private static int showStatus(CommandContext<CommandSourceStack> context) {
        for (DimensionLock dimensionLock : DimensionLock.values())
            context.getSource().sendSuccess(() -> getStatusMessageComponent(dimensionLock), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int setLockState(CommandContext<CommandSourceStack> context, DimensionLock dimensionLock,
                                  boolean lockState) {
        dimensionLock.setLocked(lockState);
        context.getSource().sendSuccess(() -> getStatusMessageComponent(dimensionLock), false);
        McProgressManager.getConfig().tryWriteAfterAction(context.getSource());
        return Command.SINGLE_SUCCESS;
    }

    private static MutableComponent getStatusMessageComponent(DimensionLock dimensionLock) {
        final Component displayName = dimensionLock.getDisplayName();
        final MutableComponent messageComponent = Component.empty().append(displayName).append(" is ");
        final Component stateComponent = dimensionLock.isLocked()
                ? Component.literal("LOCKED").withStyle(ChatFormatting.RED)
                : Component.literal("UNLOCKED").withStyle(ChatFormatting.GREEN);
        return messageComponent.append(stateComponent);
    }
}
