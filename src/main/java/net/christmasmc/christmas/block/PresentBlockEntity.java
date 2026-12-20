package net.christmasmc.christmas.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.registry.ModBlockEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.christmasmc.christmas.advent.GiftWrapperMenu;

public class PresentBlockEntity extends BlockEntity implements net.minecraft.world.WorldlyContainer, MenuProvider {
	public static final int SIZE = 27;
	/** Custom data key on a Golden Present item that was crafted or broken, so it never rolls its reward again. */
	public static final String SPENT = "xmasjolly26_spent";

	public static void markSpent(ItemStack stack) {
		var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
		tag.putBoolean(SPENT, true);
		stack.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
	}
	private final NonNullList<ItemStack> items;
	private String recipient = "";
	private String placedBy = "";
	private long lastStocked = Long.MIN_VALUE;
	private boolean generatedLoot;
	private String adventLoot = "";

	public PresentBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.PRESENT, pos, state);
		this.items = NonNullList.withSize(state.is(AdventContent.GOLDEN_PRESENT) ? 54 : SIZE, ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putString("recipient", this.recipient);
		if (!placedBy.isEmpty()) output.putString("placed_by", placedBy);
		output.putLong("last_stocked", this.lastStocked);
		output.putBoolean("generated_loot", this.generatedLoot);
		if (!adventLoot.isEmpty()) output.putString("advent_loot", adventLoot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
		this.recipient = input.getStringOr("recipient", "");
		this.placedBy = input.getStringOr("placed_by", "");
		this.lastStocked = input.getLongOr("last_stocked", Long.MIN_VALUE);
		this.generatedLoot = input.getBooleanOr("generated_loot", false);
		adventLoot = input.getStringOr("advent_loot", "");
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(this.getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		if (!canOpen(player)) return null;
		if (getBlockState().is(AdventContent.WRAPPER)) return new GiftWrapperMenu(containerId, inventory, this);
		return items.size() == 54 ? ChestMenu.sixRows(containerId, inventory, this)
				: ChestMenu.threeRows(containerId, inventory, this);
	}

	public int unlockDay() {
		return switch (adventLoot) {
			case "cabin_gift" -> 1;
			case "sleigh_course" -> 4;
			case "north_pole_outpost" -> 6;
			default -> 0;
		};
	}

	public boolean sealed() {
		return !adventLoot.isEmpty() && !AdventSchedule.unlocked(level, unlockDay());
	}

	public boolean isLockedGift() { return !recipient.isEmpty() || !adventLoot.isEmpty(); }

	public boolean canOpen(Player player) {
		return !sealed() && (recipient.isEmpty() || player.getGameProfile().name().equalsIgnoreCase(recipient));
	}

	/** A stocking hung by a player waits for the next Minecraft day, so re-hanging it cannot refill it. */
	public void markStockedToday(net.minecraft.world.level.Level level) {
		this.lastStocked = Math.floorDiv(level.getOverworldClockTime(), 24_000);
		this.setChanged();
	}

	/**
	 * Creative players (operators) and whoever locked a gift can clear a recipient lock, so a mistyped or
	 * griefing lock never leaves a permanent block. Sealed Advent presents still resist everyone until they open.
	 */
	public boolean canBreak(Player player) {
		if (canOpen(player)) return true;
		if (sealed()) return false;
		return player.getAbilities().instabuild || (!placedBy.isEmpty() && placedBy.equals(player.getUUID().toString()));
	}

	public void rememberPlacer(Player player) {
		this.placedBy = player.getUUID().toString();
		this.setChanged();
	}

	public void setRecipient(String name) {
		this.recipient = name;
		this.setChanged();
	}

	public void prepareLoot(ServerLevel level) {
		if (!adventLoot.isEmpty()) {
			if (sealed()) return;
			var key = ResourceKey.create(Registries.LOOT_TABLE, ChristmasMod.id("chests/" + adventLoot));
			var table = level.getServer().reloadableRegistries().getLootTable(key);
			var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
					.create(LootContextParamSets.CHEST);
			table.fill(this, params, level.getRandom().nextLong());
			adventLoot = "";
			generatedLoot = true;
			setChanged();
		} else if (getBlockState().is(AdventContent.GOLDEN_PRESENT) && !generatedLoot) {
			if (isEmpty()) AdventStorage.fillRarePresent(this, level);
			generatedLoot = true;
			setChanged();
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		// A Golden Present broken before anyone opened it spills its reward, since it drops as a spent box.
		boolean unopenedGolden = state.is(AdventContent.GOLDEN_PRESENT) && !generatedLoot;
		if (level instanceof ServerLevel server && (!adventLoot.isEmpty() || unopenedGolden)) prepareLoot(server);
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.recipient = components.getOrDefault(AdventStorage.RECIPIENT, "");
		var contents = components.get(DataComponents.CONTAINER);
		if (contents != null) {
			contents.copyInto(items);
			generatedLoot = true;
		}
		// Crafted Golden Presents and ones dropped by breaking a placed present are marked spent, so they never roll
		// Golden loot. A bare one, from an outpost chest or held from before, still opens with its reward.
		var custom = components.get(DataComponents.CUSTOM_DATA);
		if (custom != null && custom.copyTag().getBooleanOr(SPENT, false)) generatedLoot = true;
	}

	@Override public int[] getSlotsForFace(Direction side) {
		if (isLockedGift()) return new int[0];
		if (getBlockState().is(AdventContent.WRAPPER)) return side == Direction.DOWN ? new int[]{1} : new int[]{0, 2};
		return java.util.stream.IntStream.range(0, items.size()).toArray();
	}
	@Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		if (isLockedGift()) return false;
		if (!getBlockState().is(AdventContent.WRAPPER)) return true;
		return slot == 2 ? GiftWrapperMenu.isPaper(stack) : slot == 0 && GiftWrapperMenu.acceptsGift(stack);
	}
	@Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return !isLockedGift() && (!getBlockState().is(AdventContent.WRAPPER) || slot == 1);
	}

	public void tickAdventStorage(ServerLevel level) {
		if (getBlockState().is(AdventContent.STOCKING)) {
			long day = Math.floorDiv(level.getOverworldClockTime(), 24_000);
			if (day > lastStocked && isEmpty()) {
				var loot = new ItemStack(level.getRandom().nextBoolean() ? AdventContent.WORKSHOP_COIN : Items.COOKIE, 2);
				setItem(0, loot);
				lastStocked = day;
				setChanged();
			}
		}
		if (getBlockState().is(AdventContent.WRAPPER)
				&& getItem(GiftWrapperMenu.OUTPUT).isEmpty()
				&& GiftWrapperMenu.isPaper(getItem(GiftWrapperMenu.PAPER))
				&& level.hasNeighborSignal(getBlockPos())
				&& level.players().stream().noneMatch(player -> player.containerMenu instanceof GiftWrapperMenu menu && menu.uses(this))) {
			GiftWrapperMenu.wrapPowered(this);
		}
	}

	// Container

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : this.items) {
			if (!stack.isEmpty()) {
				return false;
			}
		}

		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack result = ContainerHelper.removeItem(this.items, slot, count);

		if (!result.isEmpty()) {
			this.setChanged();
		}

		return result;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.items.set(slot, stack);
		stack.limitSize(this.getMaxStackSize(stack));
		this.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return canOpen(player) && Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		this.items.clear();
	}
}
