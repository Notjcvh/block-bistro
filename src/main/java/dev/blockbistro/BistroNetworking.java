package dev.blockbistro;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class BistroNetworking {
	private BistroNetworking() {
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.clientboundPlay().register(OpenMenuPayload.TYPE, OpenMenuPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SelectBurgerPayload.TYPE, SelectBurgerPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SelectBurgerPayload.TYPE,
			(payload, context) -> BistroGame.selectBurger(context.player()));
	}

	public static void openMenu(net.minecraft.server.level.ServerPlayer player) {
		ServerPlayNetworking.send(player, OpenMenuPayload.INSTANCE);
	}

	public record OpenMenuPayload() implements CustomPacketPayload {
		public static final OpenMenuPayload INSTANCE = new OpenMenuPayload();
		public static final Type<OpenMenuPayload> TYPE = new Type<>(BlockBistroMod.id("open_menu"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenuPayload> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<OpenMenuPayload> type() {
			return TYPE;
		}
	}

	public record SelectBurgerPayload() implements CustomPacketPayload {
		public static final SelectBurgerPayload INSTANCE = new SelectBurgerPayload();
		public static final Type<SelectBurgerPayload> TYPE = new Type<>(BlockBistroMod.id("select_burger"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectBurgerPayload> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<SelectBurgerPayload> type() {
			return TYPE;
		}
	}
}
