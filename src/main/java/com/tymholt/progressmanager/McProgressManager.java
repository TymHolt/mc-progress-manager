package com.tymholt.progressmanager;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.config.IConfigCallback;
import com.tymholt.progressmanager.modules.border.BorderControllerModule;
import com.tymholt.progressmanager.modules.border.BorderControllerCommand;
import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.modules.dimensionlock.DimensionLockModule;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * The main class of this mod.
 */
public class McProgressManager implements ModInitializer {

	/** The Name-ID of this mod. */
	public static final String MOD_ID = "mc-progress-manager";

	private static final boolean DEBUG_FLAG = true; // TODO Make this configurable
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final ModConfig CONFIG = new ModConfig();

	@Override
	public void onInitialize() {
		McProgressManager.LOGGER.info("McProgressManager mod initialize...");

		McProgressManager.CONFIG.registerConfigurable(new IConfigCallback() {
			@Override
			public void onWrite() {
				DimensionLockModule.getInstance().writeToConfig(CONFIG);
			}

			@Override
			public void onLoad() {
				DimensionLockModule.getInstance().loadFromConfig(CONFIG);
			}
		});
		McProgressManager.CONFIG.registerConfigurable(BorderControllerModule.INSTANCE);
		McProgressManager.CONFIG.registerConfigurable(BorderControllerModule.INSTANCE.getScheduledStartConfig());

		try {
			McProgressManager.CONFIG.load();
		} catch (IOException exception) {
			logError("Could not load config: " + exception.getMessage());
		}

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BorderControllerModule.INSTANCE.stopPlayback();

			try {
				McProgressManager.CONFIG.write();
			} catch (IOException exception) {
				logError("Could not write config: " + exception.getMessage());
			}
		});

		ServerTickEvents.END_LEVEL_TICK.register(BorderControllerModule.INSTANCE::tick);

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			final LiteralArgumentBuilder<CommandSourceStack> mcpmCommand = Commands.literal("mcpm");
			DimensionLockModule.getInstance().registerCommands(mcpmCommand);
			mcpmCommand.then(BorderControllerCommand.build());
			dispatcher.register(mcpmCommand);
		});
	}

	/**
	 * @return If this mod is configured in debug mode.
	 */
	public static boolean inDebugMode() {
		return McProgressManager.DEBUG_FLAG; // TODO Make this configurable
	}

	/**
	 * Log a given message with the mods logging backend.
	 *
	 * @param message The message to log. May be {@code null}.
	 */
	public static void logInfo(String message) {
		if (message == null)
			message = "null";

		McProgressManager.LOGGER.info(message);
	}

	/**
	 * Log a given message with the mods logging backend, but only when the mod is configured for debugging, see
	 * {@link #inDebugMode()}.
	 *
	 * @param message The message to log. May be {@code null}.
	 */
	public static void logDebug(String message) {
		if (McProgressManager.inDebugMode())
			logInfo(message);
	}

	/**
	 * Log a given message with the mods logging backend.
	 *
	 * @param message The message to log. May be {@code null}.
	 */
	public static void logError(String message) {
		if (message == null)
			message = "null";

		McProgressManager.LOGGER.error(message);
	}

	/**
	 * @return The mod configuration instance.
	 */
	public static ModConfig getConfig() {
		return McProgressManager.CONFIG;
	}
}
