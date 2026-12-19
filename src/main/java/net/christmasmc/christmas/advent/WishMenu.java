package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static net.christmasmc.christmas.advent.WishCatalog.INDEX_RANGE;

/** No movable inventory slots. Only the server changes the draft or creates reward stacks. */
public final class WishMenu extends AbstractContainerMenu {
	public static final MenuType<WishMenu> TYPE = Registry.register(BuiltInRegistries.MENU, ChristmasMod.id("wish_list"),
			new MenuType<>(WishMenu::new, FeatureFlags.DEFAULT_FLAGS));
	private static final AttachmentType<Boolean> CLAIMED = AttachmentRegistry.<Boolean>builder()
			.persistent(Codec.BOOL).copyOnDeath().buildAndRegister(ChristmasMod.id("christmas_wish"));
	public static final int ADD = 0, REMOVE = INDEX_RANGE, MAX = REMOVE * 2, CLEAR = REMOVE * 3;
	public static final int REVIEW = REMOVE * 4, EDIT = REVIEW + 1, CONFIRM = REVIEW + 2;

	private final AdventEntities.Santa santa;
	private final InteractionHand hand;
	private final ItemStack book;
	public final WishCatalog.Draft draft;

	public static void initialize() {}

	private WishMenu(int id, Inventory inventory) {
		this(id, null, null, ItemStack.EMPTY, new WishCatalog.Draft(inventory.player.level()));
	}

	private WishMenu(int id, AdventEntities.Santa santa, InteractionHand hand, ItemStack book, WishCatalog.Draft draft) {
		super(TYPE, id);
		this.santa = santa;
		this.hand = hand;
		this.book = book;
		this.draft = draft;
		addDataSlots(draft);
		if (santa != null) santa.reading(true);
	}

	public static boolean claimed(ServerPlayer player) {
		return player.getAttachedOrElse(CLAIMED, false);
	}

	static void open(AdventEntities.Santa santa, ServerPlayer player, InteractionHand hand) {
		if (!AdventSchedule.unlocked(player.level(), AdventSchedule.LAST_DAY)) {
			player.sendSystemMessage(Component.literal("Santa grants wishes on " + AdventSchedule.settings().dateLabel(Math.max(1, AdventSchedule.openDay(AdventSchedule.LAST_DAY))) + "."), true);
			return;
		}
		if (claimed(player)) {
			player.sendSystemMessage(Component.literal("Your wish came true! Bring 16 Workshop Coins for a surprise."), true);
			return;
		}
		var held = player.getItemInHand(hand);
		var draft = new WishCatalog.Draft(player.level());
		if (!held.isEmpty()) {
			var content = held.get(DataComponents.WRITTEN_BOOK_CONTENT);
			if (!held.is(Items.WRITTEN_BOOK) || content == null || !content.title().raw().strip().equalsIgnoreCase("Wish List")
					|| !content.author().equalsIgnoreCase(player.getGameProfile().name())) {
				player.sendSystemMessage(Component.literal("Visit empty-handed, bring your own signed “Wish List”, or trade 16 Workshop Coins."), true);
				return;
			}
			int line = 0;
			for (var page : content.getPages(player.isTextFilteringEnabled())) {
				for (var text : page.getString().split("\\R")) {
					line++;
					if (text.isBlank()) continue;
					var error = draft.readLine(text);
					if (error != null) {
						player.sendSystemMessage(Component.literal("Wish List, line " + line + " — " + error), false);
						return;
					}
				}
			}
		}
		var book = held.copy();
		player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new WishMenu(id, santa, hand, book, draft),
				Component.literal("Santa’s Wish List")));
	}

	@Override public boolean stillValid(Player player) {
		return santa == null || player instanceof ServerPlayer visitor && !player.isSpectator()
				&& santa.isAlive() && player.isAlive() && player.level() == santa.level() && player.distanceToSqr(santa) <= 64
				&& AdventSchedule.unlocked(player.level(), AdventSchedule.LAST_DAY) && !claimed(visitor)
				&& (book.isEmpty() || ItemStack.matches(book, player.getItemInHand(hand)));
	}

	@Override public void removed(Player player) {
		super.removed(player);
		if (santa != null) santa.reading(false);
	}

	@Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

	@Override public boolean clickMenuButton(Player player, int button) {
		if (!(player instanceof ServerPlayer visitor) || player.containerMenu != this || !stillValid(player)) return false;
		if (draft.reviewing()) {
			if (button == EDIT) draft.review(false);
			else if (button == CONFIRM && !draft.full() && !draft.noDestination()) deliver(visitor);
			else return false;
		} else if (button == REVIEW && !draft.selected().isEmpty()) {
			draft.review(true);
		} else if (button >= 0 && button < REVIEW) {
			int index = button % INDEX_RANGE;
			if (index >= draft.gifts.size()) return false;
			int count = draft.count(index);
			if (button >= CLEAR) count = 0;
			else if (button >= MAX) count += draft.room(index);
			else if (button >= REMOVE) count = Math.max(0, count - 1);
			else if (draft.room(index) > 0) count++;
			else return false;
			draft.quantity(index, count);
		} else return false;
		return true;
	}

	private void deliver(ServerPlayer player) {
		// Trial pack the entire order so a full inventory never costs the player their wish.
		var space = new SimpleContainer(player.getInventory().getNonEquipmentItems().stream()
				.map(ItemStack::copy).toArray(ItemStack[]::new));
		List<ItemStack> gifts = new ArrayList<>();
		for (int i : draft.selected()) {
			var stack = draft.gifts.get(i).sample().copyWithCount(draft.count(i));
			if (!space.addItem(stack.copy()).isEmpty()) {
				draft.inventoryFull();
				return;
			}
			gifts.add(stack);
		}
		var missing = WishMaps.prepare(player, gifts);
		if (!missing.isEmpty()) {
			draft.missingMap(draft.find(BuiltInRegistries.ITEM.getKey(missing.getItem()).toString()));
			return;
		}
		player.setAttached(CLAIMED, true);
		if (!book.isEmpty()) player.getItemInHand(hand).consume(1, player);
		player.closeContainer();
		for (var gift : gifts) AdventEvents.give(player, gift);
		santa.celebrate(player.level());
		AdventSchedule.progress(player, "dear_santa", "wish");
		if (!book.isEmpty()) AdventSchedule.progress(player, "checking_it_twice", "letter");
		player.sendSystemMessage(Component.literal("Ho ho ho! Your Christmas wish came true."), false);
	}
}
