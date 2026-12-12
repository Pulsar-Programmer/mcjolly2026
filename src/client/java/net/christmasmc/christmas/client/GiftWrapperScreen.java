package net.christmasmc.christmas.client;

import java.util.Locale;

import net.christmasmc.christmas.advent.GiftWrapperMenu;
import net.christmasmc.christmas.advent.GiftWrapperMenu.Status;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class GiftWrapperScreen extends AbstractContainerScreen<GiftWrapperMenu> {
	private static final int GOLD = 0xffffd47c, CREAM = 0xfffff3d4, PINE = 0xff16483e;
	private Button wrap;
	private EditBox name;

	public GiftWrapperScreen(GiftWrapperMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 216, 228);
	}

	private static Component label(String key) {
		return Component.translatable("gui.xmasjolly26.wrapper." + key);
	}

	@Override protected void init() {
		String previous = name == null ? "" : name.getValue();
		super.init();
		name = addRenderableWidget(new EditBox(font, leftPos + 108, topPos + 55, 98, 17, label("name")));
		name.setMaxLength(GiftWrapperMenu.MAX_NAME);
		name.setHint(label("name"));
		name.setValue(previous);
		name.setTooltip(net.minecraft.client.gui.components.Tooltip.create(label("name_hint")));
		wrap = addRenderableWidget(Button.builder(label("wrap"), button -> {
			ClientPlayNetworking.send(new GiftWrapperMenu.WrapRequest(menu.containerId, name.getValue()));
		}).bounds(leftPos + 108, topPos + 95, 98, 18).build());
		updateButton();
	}

	@Override public boolean keyPressed(KeyEvent event) {
		if (name.isFocused() && !event.isEscape() && !event.isCycleFocus()) {
			name.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override protected void containerTick() {
		super.containerTick();
		updateButton();
	}

	private void updateButton() {
		Status status = menu.status();
		name.active = status != Status.COLLECT;
		if (!name.active && !name.getValue().isEmpty()) name.setValue("");
		wrap.active = status == Status.READY || status == Status.FROM_INVENTORY;
	}

	@Override public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		int x = leftPos, y = topPos;
		g.fill(x, y, x + imageWidth, y + imageHeight, 0xff231b22);
		g.fill(x + 2, y + 2, x + 214, y + 226, GOLD);
		g.fill(x + 3, y + 3, x + 213, y + 225, PINE);
		g.fill(x + 3, y + 3, x + 213, y + 19, 0xff95283b);
		g.fill(x + 3, y + 19, x + 213, y + 20, GOLD);
		g.fill(x + 3, y + 128, x + 213, y + 225, 0xff10362f);
		g.centeredText(font, title, x + 108, y + 7, CREAM);
		ItemStack preview = menu.preview();
		if (!preview.isEmpty()) {
			g.item(preview, x + 13, y + 3);
			g.item(preview, x + 187, y + 3);
		}
		g.centeredText(font, preview.isEmpty() ? label("color") : preview.getItem().getName(preview), x + 157, y + 80, CREAM);
		g.centeredText(font, label("gifts"), x + 55, y + 24, CREAM);
		g.centeredText(font, label("paper"), x + 130, y + 24, CREAM);
		g.centeredText(font, label("result"), x + 183, y + 24, GOLD);
		g.centeredText(font, "➜", x + 157, y + 39, GOLD);
		for (var slot : menu.slots) {
			int sx = x + slot.x, sy = y + slot.y;
			int rim = slot.index == GiftWrapperMenu.OUTPUT ? GOLD : 0xff749587;
			g.fill(sx - 1, sy - 1, sx + 17, sy + 17, rim);
			g.fill(sx - 1, sy - 1, sx + 16, sy + 16, 0xff081e1b);
			g.fill(sx, sy, sx + 16, sy + 16, slot.index == GiftWrapperMenu.OUTPUT ? 0xff82502d : 0xff536e66);
		}
		Status status = menu.status();
		g.centeredText(font, label(status.name().toLowerCase(Locale.ROOT)), x + 157, y + 116,
				status == Status.NEED_PAPER || status == Status.INVALID ? 0xffffaaa2 : GOLD);
		g.text(font, playerInventoryTitle, x + 27, y + 132, CREAM, false);
		g.text(font, label("hint"), x + 189 - font.width(label("hint")), y + 132, 0xffabd9c6, false);
	}

	@Override protected void extractLabels(GuiGraphicsExtractor graphics) {
		// Labels are drawn with the custom panel.
	}
}
