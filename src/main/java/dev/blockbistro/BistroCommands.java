package dev.blockbistro;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;

public final class BistroCommands {
	private BistroCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("bistro")
				.executes(BistroGame::help)
				.then(Commands.literal("create").executes(BistroGame::createRestaurant))
				.then(Commands.literal("start").executes(BistroGame::startDay))
				.then(Commands.literal("status").executes(BistroGame::status))
				.then(Commands.literal("serve").executes(BistroGame::serve))
				.then(Commands.literal("close").executes(BistroGame::closeDay)))
		);
	}
}
