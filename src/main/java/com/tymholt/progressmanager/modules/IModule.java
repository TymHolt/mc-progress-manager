package com.tymholt.progressmanager.modules;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.config.ModConfig;
import net.minecraft.commands.CommandSourceStack;

public interface IModule {

    void registerCommands(LiteralArgumentBuilder<CommandSourceStack> mcpmCommand);

    void loadFromConfig(ModConfig config);

    void writeToConfig(ModConfig config);
}
