package net.christmasmc.christmas.advent;

import java.util.ArrayList;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlock;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.StringUtil;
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

public final class GiftWrapperMenu extends AbstractContainerMenu {
	public static final MenuType<GiftWrapperMenu> TYPE = Registry.register(BuiltInRegistries.MENU, ChristmasMod.id("gift_wrapper"),
			new MenuType<>(GiftWrapperMenu::new, FeatureFlags.DEFAULT_FLAGS));
	// Keep the existing block inventory indices for saved worlds and hoppers.
	public static final int OUTPUT = 1, PAPER = 2;
	private static final int SIZE = PresentBlockEntity.SIZE;
	private final Container wrapper;
	private final Inventory inventory;

	public static final int MAX_NAME = 50;

	public record WrapRequest(int menuId, String name) implements CustomPacketPayload {
		public static final Type<WrapRequest> TYPE = new Type<>(ChristmasMod.id("wrap_gift"));
		public static final StreamCodec<RegistryFriendlyByteBuf, WrapRequest> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, WrapRequest::menuId,
				ByteBufCodecs.stringUtf8(MAX_NAME), WrapRequest::name, WrapRequest::new);

		@Override public Type<WrapRequest> type() { return TYPE; }
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(WrapRequest.TYPE, WrapRequest.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WrapRequest.TYPE, (request, context) -> {
			var player = context.player();
			if (player.containerMenu instanceof GiftWrapperMenu menu && menu.containerId == request.menuId()) {
				menu.wrap(player, request.name());
			}
		});
	}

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
					@Override public boolean mayPlace(ItemStack stack) { return isPaper(stack); }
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

	public static boolean isPaper(ItemStack stack) {
		return AdventContent.PAPER_TO_PRESENT.containsKey(stack.getItem());
	}

	public ItemStack preview() {
		ItemStack result = wrapper.getItem(OUTPUT);
		if (!result.isEmpty()) return result;
		ItemStack paper = wrapper.getItem(PAPER);
		if (!isPaper(paper)) {
			int slot = findPaper(inventory);
			if (slot < 0) return ItemStack.EMPTY;
			paper = inventory.getItem(slot);
		}
		return new ItemStack(AdventContent.PAPER_TO_PRESENT.get(paper.getItem()));
	}

	public static boolean acceptsGift(ItemStack stack) {
		// Bundles can carry wrapped presents, so wrapping one would let gifts nest without limit.
		return !stack.has(DataComponents.CONTAINER) && !stack.has(DataComponents.BUNDLE_CONTENTS) && !isPaper(stack);
	}

	public boolean uses(Container storage) { return wrapper == storage; }

	@Override public boolean stillValid(Player player) {
		return wrapper.stillValid(player);
	}

	@Override public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = getSlot(index);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack original = stack.copy();
		if (index < SIZE) {
			if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
		} else if (isPaper(stack)) {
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
			if (isPaper(inventory.getItem(i))) return i;
		}
		return -1;
	}

	private static Status machineStatus(Container wrapper) {
		if (!wrapper.getItem(OUTPUT).isEmpty()) return Status.COLLECT;
		boolean empty = true;
		for (int i = 0; i < SIZE; i++) {
			if (i == OUTPUT || i == PAPER || wrapper.getItem(i).isEmpty()) continue;
			if (!acceptsGift(wrapper.getItem(i))) return Status.INVALID;
			empty = false;
		}
		if (empty) return Status.EMPTY;
		if (isPaper(wrapper.getItem(PAPER))) return Status.READY;
		return Status.NEED_PAPER;
	}

	public Status status() {
		Status status = machineStatus(wrapper);
		return status == Status.NEED_PAPER && findPaper(inventory) >= 0 ? Status.FROM_INVENTORY : status;
	}

	public static void wrapPowered(PresentBlockEntity machine) {
		if (machineStatus(machine) == Status.READY) {
			pack(machine, machine.removeItem(PAPER, 1), "");
		}
	}

	public boolean wrap(Player player, String name) {
		if (!(wrapper instanceof PresentBlockEntity machine) || !(player.level() instanceof ServerLevel level)
				|| player.isSpectator() || !stillValid(player)) return false;
		Status state = status();
		if (state != Status.READY && state != Status.FROM_INVENTORY) return false;
		ItemStack paper = state == Status.FROM_INVENTORY ? inventory.removeItem(findPaper(inventory), 1) : wrapper.removeItem(PAPER, 1);
		pack(wrapper, paper, StringUtil.filterText(name).trim());
		PresentBlock.burstConfetti(level, machine.getBlockPos());
		if (player instanceof net.minecraft.server.level.ServerPlayer wrapperUser)
			AdventSchedule.progress(wrapperUser, "thats_a_wrap", "wrap");
		broadcastChanges();
		return true;
	}

	private static void pack(Container wrapper, ItemStack paper, String name) {
		var contents = new ArrayList<ItemStack>();
		for (int i = 0; i < SIZE; i++) {
			if (i != OUTPUT && i != PAPER && !wrapper.getItem(i).isEmpty()) contents.add(wrapper.removeItemNoUpdate(i));
		}
		ItemStack present = new ItemStack(AdventContent.PAPER_TO_PRESENT.get(paper.getItem()));
		present.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
		if (!name.isBlank()) {
			present.set(DataComponents.CUSTOM_NAME, Component.literal(name));
			if (AdventStorage.validRecipient(name)) present.set(AdventStorage.RECIPIENT, name);
		}
		wrapper.setItem(OUTPUT, present);
	}
}
