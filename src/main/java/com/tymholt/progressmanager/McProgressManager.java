package com.tymholt.progressmanager;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tymholt.progressmanager.config.ConfigCommand;
import com.tymholt.progressmanager.game.NotificationHelper;
import com.tymholt.progressmanager.modules.IModule;
import com.tymholt.progressmanager.modules.border.BorderModule;
import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.modules.dimensionlock.DimensionLockModule;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * The main class of this mod.
 */
public class McProgressManager implements ModInitializer {

	/** The Name-ID of this mod. */
	public static final String MOD_ID = "mc-progress-manager";

	private static final String DEBUG_CONFIG_KEY = "debug";
	private static boolean DEBUG_FLAG = false;
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final ModConfig CONFIG = new ModConfig();
	private static final IModule[] MODULES = new IModule[] {
		DimensionLockModule.getInstance(),
		BorderModule.getInstance()
	};

	@Override
	public void onInitialize() {
		LOGGER.info("McProgressManager mod initialize...");

		tryConfigLoad();
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			// TODO WTF do we do here
			// BorderModule.stopPlayback();
			tryConfigWrite();
		});

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			for (IModule module : MODULES)
				module.onTick(level);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			final LiteralArgumentBuilder<CommandSourceStack> mcpmCommand = Commands.literal("mcpm");
			mcpmCommand.then(ConfigCommand.build());
			for (IModule module : MODULES)
				module.init(mcpmCommand);
			dispatcher.register(mcpmCommand);
		});
	}

	/**
	 * @return If this mod is configured in debug mode.
	 */
	public static boolean inDebugMode() {
		return DEBUG_FLAG;
	}

	/**
	 * Enable or disable the mod debug mode.
	 *
	 * @param enabled Whether debug mode should be enabled.
	 */
	public static void setDebugMode(boolean enabled) {
		DEBUG_FLAG = enabled;
	}

	/**
	 * Log a given message with the mods logging backend.
	 *
	 * @param message The message to log. May be {@code null}.
	 */
	public static void logInfo(String message) {
		if (message == null)
			message = "null";

		LOGGER.info(message);
	}

	/**
	 * Log a given message with the mods logging backend, but only when the mod is configured for debugging, see
	 * {@link #inDebugMode()}.
	 *
	 * @param message The message to log. May be {@code null}.
	 */
	public static void logDebug(String message) {
		if (inDebugMode())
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

		LOGGER.error(message);
	}

	/**
	 * @return The mod configuration instance.
	 */
	public static ModConfig getConfig() {
		return CONFIG;
	}

	/**
	 * Try writing the mod config. In case of failure, the error is logged and the given source informed. All modules
	 * are requested to write their data.
	 *
	 * @param source The source of the action (probably a player). May be {@code null}.
	 */
	public static void tryConfigWrite(CommandSourceStack source) {
		try {
			for (IModule module : MODULES)
				module.writeToConfig(CONFIG);

			NotificationHelper.writeToConfig(CONFIG);
			CONFIG.setBoolean(DEBUG_CONFIG_KEY, DEBUG_FLAG);
			CONFIG.write();
		} catch (IOException exception) {
			final String errorMessage = "Exception while writing config: " + exception.getMessage();
			logError(errorMessage);

			if (inDebugMode())
				exception.printStackTrace();

			if (source != null)
				source.sendFailure(Component.literal(errorMessage));
		}
	}

	/**
	 * Try writing the mod config. In case of failure, the error is logged. All modules are requested to write their
	 * data.
	 */
	public static void tryConfigWrite() {
		tryConfigWrite(null);
	}

	/**
	 * Try loading the mod config. In case of failure, the error is logged and the given source informed. All modules
	 * are requested to reload their data.
	 *
	 * @param source The source of the action (probably a player). May be {@code null}.
	 * @return {@code true} if the configuration was loaded successfully.
	 */
	public static boolean tryConfigLoad(CommandSourceStack source) {
		try {
			CONFIG.load();

			DEBUG_FLAG = CONFIG.getBoolean(DEBUG_CONFIG_KEY, false);
			NotificationHelper.loadFromConfig(CONFIG);
			for (IModule module : MODULES)
				module.loadFromConfig(CONFIG);
			return true;
		} catch (IOException exception) {
			final String errorMessage = "Exception while loading config: " + exception.getMessage();
			logError(errorMessage);

			if (inDebugMode())
				exception.printStackTrace();

			if (source != null)
				source.sendFailure(Component.literal(errorMessage));
			return false;
		}
	}

	/**
	 * Try loading the mod config. In case of failure, the error is logged. All modules are requested to reload
	 * their data.
	 */
	public static void tryConfigLoad() {
		tryConfigLoad(null);
	}
}
