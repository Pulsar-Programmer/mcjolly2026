package net.christmasmc.christmas.client;

import net.christmasmc.christmas.advent.ToymakerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ToymakerScreen extends CraftingScreen {
	public ToymakerScreen(ToymakerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override public void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		super.renderBg(graphics, partialTick, mouseX, mouseY);
		int x = leftPos + 128;
		int y = topPos + 56;
		graphics.fill(x, y, x + 18, y + 18, 0xff373737);
		graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xff8b8b8b);
		var label = Component.translatable("gui.christmas.catalyst");
		graphics.drawString(font, label, x - font.width(label) - 3, y + 5, 0xff404040, false);
	}
}
