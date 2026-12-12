package net.christmasmc.christmas.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.christmasmc.christmas.advent.WishMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static net.christmasmc.christmas.advent.WishCatalog.*;

public final class WishScreen extends AbstractContainerScreen<WishMenu> {
	private static final int INK = 0xff422b26, PINE = 0xff185346, RED = 0xff932c38, GOLD = 0xfff4cb70;
	private static final int PAPER = 0xfffff0cf, WHITE = 0xfffffaf0, SHADE = 0xffe5cba2;
	private static final int PAGE_SIZE = 20;
	private static final List<String> FEATURED = List.of(
			"diamond", "emerald", "iron ingot", "netherite ingot", "elytra",
			"jungle sapling", "mangrove propagule", "bamboo", "cactus", "cocoa beans",
			"axolotl bucket", "tadpole bucket", "sniffer egg", "bee nest with bees", "sponge",
			"shulker box", "enchanted book mending", "beacon", "totem of undying", "firework rocket 3");

	private final List<Integer> results = new ArrayList<>();
	private final List<String> terms = new ArrayList<>();
	private final List<WishButton> tiles = new ArrayList<>();
	private final List<WishButton> adjust = new ArrayList<>();
	private List<Integer> selected = List.of();
	private WishButton review, edit, confirm, previous, next, clear;
	private EditBox search;
	private int page;
	private int revision;

	public WishScreen(WishMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = 308;
		this.imageHeight = 220;
		for (var gift : menu.draft.gifts) {
			terms.add((gift.sample().getHoverName().getString() + " " + gift.name() + " " + gift.key()).toLowerCase(Locale.ROOT));
		}
	}

	@Override protected void init() {
		super.init();
		tiles.clear();
		adjust.clear();
		String query = search == null ? "" : search.getValue();
		search = addRenderableWidget(new EditBox(font, leftPos + 10, topPos + 31, 115, 17, Component.literal("Search gifts")));
		search.setMaxLength(64);
		search.setHint(Component.literal("Search gifts…"));
		search.setValue(query);
		search.setResponder(value -> { page = 0; filter(value); });
		clear = button(128, 31, 18, 17, "×", input -> { search.setValue(""); setFocused(search); });
		clear.setTooltip(Tooltip.create(Component.literal("Clear search")));
		for (int i = 0; i < PAGE_SIZE; i++) {
			int slot = i;
			tiles.add(button(10 + i % 5 * 28, 53 + i / 5 * 31, 26, 29, "", input ->
					send((input.hasShiftDown() ? WishMenu.MAX : WishMenu.ADD) + results.get(page * PAGE_SIZE + slot))));
		}
		for (int i = 0; i < MAX_LINES; i++) {
			int row = i;
			for (int direction = 0; direction < 2; direction++) {
				boolean plus = direction == 1;
				adjust.add(button(265 + direction * 17, 48 + i * 17, 16, 16, plus ? "+" : "−", input -> {
					int action = plus ? WishMenu.ADD : WishMenu.REMOVE;
					if (input.hasShiftDown()) action = plus ? WishMenu.MAX : WishMenu.CLEAR;
					send(action + selected.get(row));
				}));
			}
		}
		previous = button(10, 180, 22, 16, "<", input -> changePage(-1));
		next = button(124, 180, 22, 16, ">", input -> changePage(1));
		review = button(199, 190, 98, 20, "Review wish", input -> send(WishMenu.REVIEW));
		edit = button(24, 189, 100, 20, "Keep editing", input -> send(WishMenu.EDIT));
		confirm = button(159, 189, 124, 20, "Send to Santa", input -> send(WishMenu.CONFIRM));
		confirm.color = RED;
		filter(query);
	}

	private void filter(String query) {
		results.clear();
		var words = query.strip().toLowerCase(Locale.ROOT).split("\\s+");
		for (int i = 0; i < terms.size(); i++) {
			boolean match = true;
			for (String word : words) if (!terms.get(i).contains(word)) { match = false; break; }
			if (match) results.add(i);
		}
		if (query.isBlank()) {
			results.sort(Comparator.comparingInt(i -> {
				int rank = FEATURED.indexOf(menu.draft.gifts.get(i).name());
				return rank < 0 ? PAGE_SIZE : rank;
			}));
		}
		updateButtons();
	}

	private void changePage(int delta) {
		page = Math.clamp(page + delta, 0, Math.max(0, (results.size() - 1) / PAGE_SIZE));
		updateButtons();
	}

	@Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (menu.draft.reviewing() || vertical == 0) return super.mouseScrolled(x, y, horizontal, vertical);
		changePage(vertical < 0 ? 1 : -1);
		return true;
	}

	@Override public boolean keyPressed(KeyEvent event) {
		// The inventory key is also a perfectly ordinary letter in a search.
		if (search.isFocused() && search.isVisible() && !event.isEscape() && !event.isCycleFocus()) {
			search.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}

	private WishButton button(int x, int y, int width, int height, String text, Consumer<InputWithModifiers> action) {
		return addRenderableWidget(new WishButton(x, y, width, height, text, action));
	}

	private void send(int action) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
	}

	@Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (revision != menu.draft.revision()) updateButtons();
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private void updateButtons() {
		var draft = menu.draft;
		revision = draft.revision();
		boolean reviewing = draft.reviewing();
		selected = draft.selected();
		search.visible = !reviewing;
		clear.visible = !reviewing;
		clear.active = !search.getValue().isEmpty();
		previous.visible = !reviewing;
		previous.active = page > 0;
		next.visible = !reviewing;
		next.active = (page + 1) * PAGE_SIZE < results.size();
		for (int i = 0; i < tiles.size(); i++) {
			var tile = tiles.get(i);
			int slot = page * PAGE_SIZE + i;
			tile.visible = !reviewing && slot < results.size();
			if (!tile.visible) continue;
			int index = results.get(slot);
			var gift = draft.gifts.get(index);
			tile.stack = gift.sample();
			tile.price = gift.price();
			tile.active = draft.room(index) > 0;
			tile.color = draft.count(index) > 0 ? 0xffb9dfc1 : WHITE;
			var name = gift.label();
			tile.setMessage(name);
			tile.setTooltip(Tooltip.create(name.copy().append("\n" + gift.price() + " stars each • Limit " + gift.limit()
					+ "\n" + (tile.active ? "Shift-click for maximum" : draft.count(index) >= gift.limit() ? "Limit reached"
					: draft.count(index) == 0 && selected.size() == MAX_LINES ? "Eight gifts selected" : "Not enough stars"))));
		}
		for (int i = 0; i < adjust.size(); i++) {
			var button = adjust.get(i);
			boolean show = !reviewing && i / 2 < selected.size();
			button.visible = show;
			if (!show) continue;
			int index = selected.get(i / 2);
			boolean plus = i % 2 != 0;
			button.active = !plus || draft.room(index) > 0;
			button.setTooltip(Tooltip.create(draft.gifts.get(index).label().copy()
					.append("\n" + draft.count(index) * draft.gifts.get(index).price() + " stars"
							+ (plus ? "\nShift-click for maximum" : "\nShift-click to remove all"))));
		}
		review.visible = !reviewing;
		review.active = !selected.isEmpty();
		edit.visible = reviewing;
		confirm.visible = reviewing;
		confirm.active = !draft.full() && !draft.noDestination();
	}

	@Override public void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		g.fill(0, 0, width, height, 0x80091919);
		int x = leftPos, y = topPos;
		g.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, INK);
		g.fill(x, y, x + imageWidth, y + imageHeight, GOLD);
		g.fill(x + 2, y + 2, x + 306, y + 218, PAPER);
		g.fill(x + 2, y + 2, x + 306, y + 25, PINE);
		for (int i = 0; i < 38; i++) g.fill(x + 2 + i * 8, y + 25, x + 6 + i * 8, y + 27, RED);
		if (!menu.draft.reviewing()) g.fill(x + 154, y + 33, x + 155, y + 184, SHADE);
	}

	@Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
		var draft = menu.draft;
		g.renderItem(Items.WRITABLE_BOOK.getDefaultInstance(), 9, 5);
		g.drawString(font, title, 30, 10, WHITE, false);
		String stars = draft.remaining() + " / " + BUDGET + " stars left";
		g.drawString(font, stars, 297 - font.width(stars), 10, GOLD, false);
		if (draft.reviewing()) {
			g.drawString(font, "Dear Santa, for Christmas I would like…", 24, 33, RED, false);
			String note = draft.full() ? "Make room in your inventory and try again."
					: draft.noDestination() ? "No destination nearby. Remove the marked map."
					: "Sending uses your one Christmas wish.";
			g.drawString(font, note, 24, 174, RED, false);
		} else {
			g.drawString(font, "My list  " + selected.size() + " / " + MAX_LINES, 161, 35, RED, false);
			if (selected.isEmpty()) {
				g.drawString(font, "Choose up to eight gifts.", 161, 53, INK, false);
				g.drawString(font, "Hover to see limits.", 161, 70, INK, false);
				g.drawString(font, "One wish per player.", 161, 87, INK, false);
			}
			String pages = results.isEmpty() ? "No matches" : (page + 1) + " / " + Math.ceilDiv(results.size(), PAGE_SIZE);
			g.drawString(font, pages, 78 - font.width(pages) / 2, 184, PINE, false);
			g.drawString(font, "Click to add • Shift-click for max", 11, 202, PINE, false);
		}
		for (int row = 0; row < selected.size(); row++) {
			int index = selected.get(row);
			var gift = draft.gifts.get(index);
			int x = draft.reviewing() ? 24 : 161;
			int y = draft.reviewing() ? 44 + row * 16 : 48 + row * 17;
			g.renderItem(gift.sample(), x, y);
			String name = (draft.count(index) == 1 && !draft.reviewing() ? "" : draft.count(index) + "× ") + gift.label().getString();
			int width = draft.reviewing() ? 191 : 84;
			String label = font.width(name) <= width ? name : font.plainSubstrByWidth(name, width - 7) + "…";
			g.drawString(font, label, x + 18, y + 4, draft.missingIndex() == index ? RED : INK, false);
			if (draft.reviewing()) {
				String cost = draft.count(index) * gift.price() + " stars";
				g.drawString(font, cost, 282 - font.width(cost), y + 4, PINE, false);
			}
		}
	}

	private class WishButton extends Button {
		private final Consumer<InputWithModifiers> action;
		int color = PINE;
		ItemStack stack = ItemStack.EMPTY;
		int price;

		WishButton(int x, int y, int w, int h, String text, Consumer<InputWithModifiers> action) {
			super(leftPos + x, topPos + y, w, h, Component.literal(text), button -> {}, DEFAULT_NARRATION);
			this.action = action;
		}

		@Override public void onPress(InputWithModifiers input) { action.accept(input); }

		@Override protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			g.fill(x, y, x + w, y + h, isHoveredOrFocused() ? RED : stack.isEmpty() ? INK : SHADE);
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? SHADE : isHoveredOrFocused() ? GOLD : color);
			if (!stack.isEmpty()) {
				g.renderItem(stack, x + 5, y + 2);
				String label = Integer.toString(price);
				g.drawString(font, label, x + (w - font.width(label)) / 2, y + 19, INK, false);
			} else {
				g.drawString(font, getMessage(), x + (w - font.width(getMessage())) / 2, y + (h - 8) / 2,
						!active || isHoveredOrFocused() ? INK : WHITE, false);
			}
		}
	}
}
