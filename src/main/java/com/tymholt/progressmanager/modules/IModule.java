package com.tymholt.progressmanager.modules;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.config.ModConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;

public interface IModule {

    /**
     * Register module subcommands to the given parent command and other initializations.
     *
     * @param mcpmCommand The /mcpm command to register the modules subcommands.
     */
    void init(LiteralArgumentBuilder<CommandSourceStack> mcpmCommand);

    /**
     * Load the module data from the given {@link ModConfig}.
     *
     * @param config The config to load from.
     */
    void loadFromConfig(ModConfig config);

    /**
     * Write the module data to the given {@link ModConfig}.
     *
     * @param config the config to write to.
     */
    void writeToConfig(ModConfig config);

    /**
     * Called every tick.
     *
     * @param level The level to tick for.
     */
    void onTick(ServerLevel level);
}
