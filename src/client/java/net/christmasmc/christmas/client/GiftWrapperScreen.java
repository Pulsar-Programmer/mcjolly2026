package net.christmasmc.christmas.client;

import java.util.Locale;

import net.christmasmc.christmas.advent.GiftWrapperMenu;
import net.christmasmc.christmas.advent.GiftWrapperMenu.Status;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class GiftWrapperScreen extends AbstractContainerScreen<GiftWrapperMenu> {
	private static final int GOLD = 0xffffd47c, CREAM = 0xfffff3d4, PINE = 0xff16483e;
	private int style;
	private Button wrap;

	public GiftWrapperScreen(GiftWrapperMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = 216;
		this.imageHeight = 228;
	}

	private static Component label(String key) {
		return Component.translatable("gui.christmas.wrapper." + key);
	}

	private Component styleName() {
		return GiftWrapperMenu.STYLES.get(style).getName();
	}

	@Override protected void init() {
		super.init();
		addRenderableWidget(Button.builder(styleName(), button -> {
			style = (style + 1) % GiftWrapperMenu.STYLES.size();
			button.setMessage(styleName());
		}).bounds(leftPos + 108, topPos + 59, 98, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(label("change"))).build());
		wrap = addRenderableWidget(Button.builder(label("wrap"), button -> {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, style);
		}).bounds(leftPos + 108, topPos + 83, 98, 20).build());
		updateButton();
	}

	@Override protected void containerTick() {
		super.containerTick();
		updateButton();
	}

	private void updateButton() {
		Status status = menu.status();
		wrap.active = status == Status.READY || status == Status.FROM_INVENTORY;
	}

	@Override public void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		g.fill(x, y, x + imageWidth, y + imageHeight, 0xff231b22);
		g.fill(x + 2, y + 2, x + 214, y + 226, GOLD);
		g.fill(x + 3, y + 3, x + 213, y + 225, PINE);
		g.fill(x + 3, y + 3, x + 213, y + 19, 0xff95283b);
		g.fill(x + 3, y + 19, x + 213, y + 20, GOLD);
		g.fill(x + 3, y + 128, x + 213, y + 225, 0xff10362f);
		g.drawCenteredString(font, title, x + 108, y + 7, CREAM);
		g.renderItem(new ItemStack(GiftWrapperMenu.STYLES.get(style)), x + 13, y + 3);
		g.renderItem(new ItemStack(GiftWrapperMenu.STYLES.get(style)), x + 187, y + 3);
		g.drawCenteredString(font, label("gifts"), x + 55, y + 24, CREAM);
		g.drawCenteredString(font, label("paper"), x + 130, y + 24, CREAM);
		g.drawCenteredString(font, label("result"), x + 183, y + 24, GOLD);
		g.drawCenteredString(font, "➜", x + 157, y + 39, GOLD);
		for (var slot : menu.slots) {
			int sx = x + slot.x, sy = y + slot.y;
			int rim = slot.index == GiftWrapperMenu.OUTPUT ? GOLD : 0xff749587;
			g.fill(sx - 1, sy - 1, sx + 17, sy + 17, rim);
			g.fill(sx - 1, sy - 1, sx + 16, sy + 16, 0xff081e1b);
			g.fill(sx, sy, sx + 16, sy + 16, slot.index == GiftWrapperMenu.OUTPUT ? 0xff82502d : 0xff536e66);
		}
		Status status = menu.status();
		g.drawCenteredString(font, label(status.name().toLowerCase(Locale.ROOT)), x + 157, y + 110,
				status == Status.NEED_PAPER || status == Status.INVALID ? 0xffffaaa2 : GOLD);
		g.drawString(font, playerInventoryTitle, x + 27, y + 132, CREAM, false);
		g.drawString(font, label("hint"), x + 189 - font.width(label("hint")), y + 132, 0xffabd9c6, false);
	}

	@Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		// Labels are drawn with the custom panel.
	}
}
