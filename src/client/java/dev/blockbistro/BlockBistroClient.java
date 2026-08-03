package dev.blockbistro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class BlockBistroClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(BistroNetworking.OpenMenuPayload.TYPE,
			(payload, context) -> context.client().setScreenAndShow(new MenuSelectionScreen()));
	}
}
