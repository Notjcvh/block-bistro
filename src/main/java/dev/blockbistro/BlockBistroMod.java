package dev.blockbistro;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BlockBistroMod implements ModInitializer {
	public static final String MOD_ID = "block_bistro";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModContent.register();
		BistroNetworking.registerPayloads();
		BistroCommands.register();
		BistroGame.registerEvents();
		LOGGER.info("Block Bistro is ready for service.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
