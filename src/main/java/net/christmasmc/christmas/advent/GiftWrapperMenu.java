package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.List;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlock;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;

public final class GiftWrapperMenu extends AbstractContainerMenu {
	public static final MenuType<GiftWrapperMenu> TYPE = Registry.register(BuiltInRegistries.MENU, ChristmasMod.id("gift_wrapper"),
			new MenuType<>(GiftWrapperMenu::new, FeatureFlags.DEFAULT_FLAGS));
	public static final List<Block> STYLES = List.of(AdventContent.GOLDEN_PRESENT, ModBlocks.RED_PRESENT,
			ModBlocks.GREEN_PRESENT, ModBlocks.BLUE_PRESENT);
	// Keep the existing block inventory indices for saved worlds and hoppers.
	public static final int OUTPUT = 1, PAPER = 2;
	private static final int SIZE = PresentBlockEntity.SIZE;
	private final Container wrapper;
	private final Inventory inventory;

	public static void initialize() {}

	private GiftWrapperMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(SIZE));
	}

	public GiftWrapperMenu(int id, Inventory inventory, Container wrapper) {
		super(TYPE, id);
		this.wrapper = wrapper;
		this.inventory = inventory;
		for (int i = 0; i < SIZE; i++) {
			if (i == OUTPUT) {
				addSlot(new Slot(wrapper, i, 175, 35, Slot.Section.RESULT) {
					@Override public boolean mayPlace(ItemStack stack) { return false; }
				});
			} else if (i == PAPER) {
				addSlot(new Slot(wrapper, i, 122, 35, Slot.Section.SECOND_INPUT) {
					@Override public boolean mayPlace(ItemStack stack) { return stack.is(AdventContent.WRAPPING_PAPER); }
				});
			} else {
				int cell = i == 0 ? 0 : i - 2;
				addSlot(new Slot(wrapper, i, 11 + cell % 5 * 18, 35 + cell / 5 * 18, Slot.Section.INPUT) {
					@Override public boolean mayPlace(ItemStack stack) { return acceptsGift(stack); }
				});
			}
		}
		addStandardInventorySlots(inventory, 28, 144);
	}

	public static boolean acceptsGift(ItemStack stack) {
		return !stack.has(DataComponents.CONTAINER) && !stack.is(AdventContent.WRAPPING_PAPER);
	}

	public boolean uses(Container storage) { return wrapper == storage; }

	@Override public boolean stillValid(Player player) {
		return wrapper.stillValid(player) && AdventSchedule.unlocked(player.level(), 11);
	}

	@Override public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = getSlot(index);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack original = stack.copy();
		if (index < SIZE) {
			if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
		} else if (stack.is(AdventContent.WRAPPING_PAPER)) {
			if (!moveItemStackTo(stack, PAPER, PAPER + 1, false)) return ItemStack.EMPTY;
		} else {
			if (!acceptsGift(stack)) return ItemStack.EMPTY;
			// Never merge into an occupied result, even if it matches the incoming stack.
			moveItemStackTo(stack, 0, 1, false);
			if (!stack.isEmpty()) moveItemStackTo(stack, 3, SIZE, false);
			if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		slot.onTake(player, stack);
		return original;
	}

	public enum Status { COLLECT, INVALID, EMPTY, NEED_PAPER, READY, FROM_INVENTORY }

	private static int findPaper(Inventory inventory) {
		for (int i = 0; i < 36; i++) {
			if (inventory.getItem(i).is(AdventContent.WRAPPING_PAPER)) return i;
		}
		return -1;
	}

	public Status status() {
		if (!wrapper.getItem(OUTPUT).isEmpty()) return Status.COLLECT;
		boolean empty = true;
		for (int i = 0; i < SIZE; i++) {
			if (i == OUTPUT || i == PAPER || wrapper.getItem(i).isEmpty()) continue;
			if (!acceptsGift(wrapper.getItem(i))) return Status.INVALID;
			empty = false;
		}
		if (empty) return Status.EMPTY;
		if (wrapper.getItem(PAPER).is(AdventContent.WRAPPING_PAPER)) return Status.READY;
		return findPaper(inventory) >= 0 ? Status.FROM_INVENTORY : Status.NEED_PAPER;
	}

	@Override public boolean clickMenuButton(Player player, int style) {
		if (!(wrapper instanceof PresentBlockEntity machine) || !(player.level() instanceof ServerLevel level)
				|| player.isSpectator() || !stillValid(player) || style < 0 || style >= STYLES.size()) return false;
		Status state = status();
		if (state != Status.READY && state != Status.FROM_INVENTORY) return false;
		if (state == Status.FROM_INVENTORY) inventory.removeItem(findPaper(inventory), 1);
		else wrapper.removeItem(PAPER, 1);
		var contents = new ArrayList<ItemStack>();
		for (int i = 0; i < SIZE; i++) {
			if (i != OUTPUT && i != PAPER && !wrapper.getItem(i).isEmpty()) contents.add(wrapper.removeItemNoUpdate(i));
		}
		wrapper.setItem(OUTPUT, wrapped(STYLES.get(style), contents));
		PresentBlock.burstConfetti(level, machine.getBlockPos());
		broadcastChanges();
		return true;
	}

	public static ItemStack wrapped(Block style, List<ItemStack> contents) {
		ItemStack present = new ItemStack(style);
		present.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
		return present;
	}
}
