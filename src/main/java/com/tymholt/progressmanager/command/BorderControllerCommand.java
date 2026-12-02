package com.tymholt.progressmanager.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.border.WorldBorder;

/**
 * The command for displaying world border information.
 */
public final class BorderControllerCommand {

    private BorderControllerCommand() {}

    /**
     * @return The world border subcommand for {@code /mcpm}.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("border")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER))
                .executes(BorderControllerCommand::showBorder);
    }

    private static int showBorder(CommandContext<CommandSourceStack> context) {
        final CommandSourceStack source = context.getSource();
        final ServerLevel level = source.getLevel();
        final WorldBorder border = level.getWorldBorder();
        source.sendSuccess(() -> Component.literal(String.format(
                "World border in %s: center X %.2f, Z %.2f, diameter %.2f blocks",
                level.dimension().identifier(), border.getCenterX(), border.getCenterZ(), border.getSize())), false);
        return Command.SINGLE_SUCCESS;
    }
}
