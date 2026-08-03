package dev.blockbistro;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class MenuSelectionScreen extends Screen {
	private static final int CARD_WIDTH = 220;
	private static final int CARD_HEIGHT = 150;

	public MenuSelectionScreen() {
		super(Component.literal("Choose Your Menu"));
	}

	@Override
	protected void init() {
		int cardX = (width - CARD_WIDTH) / 2;
		int cardY = (height - CARD_HEIGHT) / 2;
		addRenderableWidget(Button.builder(Component.literal("Choose Burger"), button -> {
			ClientPlayNetworking.send(BistroNetworking.SelectBurgerPayload.INSTANCE);
			minecraft.setScreenAndShow(null);
		}).bounds(cardX + 35, cardY + 108, CARD_WIDTH - 70, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		extractTransparentBackground(graphics);
		int cardX = (width - CARD_WIDTH) / 2;
		int cardY = (height - CARD_HEIGHT) / 2;

		graphics.fill(cardX, cardY, cardX + CARD_WIDTH, cardY + CARD_HEIGHT, 0xEE2B1D17);
		graphics.outline(cardX, cardY, CARD_WIDTH, CARD_HEIGHT, 0xFFFFC66D);
		graphics.centeredText(font, title, width / 2, cardY + 14, 0xFFFFFFFF);
		graphics.item(new ItemStack(ModContent.BURGER), width / 2 - 8, cardY + 42);
		graphics.centeredText(font, Component.literal("Burger"), width / 2, cardY + 66, 0xFFFFD27F);
		graphics.centeredText(font, Component.literal("The only menu item—for now!"), width / 2, cardY + 82, 0xFFD6D6D6);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}
}
