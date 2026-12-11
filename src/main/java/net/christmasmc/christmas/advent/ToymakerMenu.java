package net.christmasmc.christmas.advent;

import java.util.Set;

import net.christmasmc.christmas.ChristmasMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class ToymakerMenu extends CraftingMenu {
	public static final MenuType<ToymakerMenu> TYPE = Registry.register(BuiltInRegistries.MENU, ChristmasMod.id("toymakers_workbench"),
			new MenuType<>(ToymakerMenu::new, FeatureFlags.DEFAULT_FLAGS));
	private static final Set<String> SPECIAL_RECIPES = Set.of("cryo_ingot", "cryo_helmet", "cryo_chestplate", "cryo_leggings",
			"cryo_boots", "icicle_bow", "snowball_cannon", "nutcracker_kit", "gingerbread_golem_kit",
			"chain_grapple", "north_pole_compass", "gift_wrapper");

	private static final ThreadLocal<Boolean> CATALYST_AVAILABLE = ThreadLocal.withInitial(() -> false);
	private static final int CATALYST_SLOT = 46;
	private final ContainerLevelAccess access;
	private final SimpleContainer catalyst = new SimpleContainer(1);

	public ToymakerMenu(int id, Inventory inventory) {
		this(id, inventory, ContainerLevelAccess.NULL);
	}

	public ToymakerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
		super(id, inventory, access);
		this.access = access;
		addSlot(new Slot(catalyst, 0, 129, 57, Slot.Section.SECOND_INPUT) {
			@Override public boolean mayPlace(ItemStack stack) { return stack.is(AdventContent.PEPPERMINT_SHARD); }
			@Override public void setChanged() {
				super.setChanged();
				slotsChanged(catalyst);
			}
		});
	}

	public static void initialize() {}

	public static boolean requiresBench(Identifier id) {
		return id.getNamespace().equals(ChristmasMod.MOD_ID) && SPECIAL_RECIPES.contains(id.getPath());
	}

	public static boolean allowsRecipe(Identifier id) { return !requiresBench(id) || CATALYST_AVAILABLE.get(); }

	public boolean hasCatalyst() { return catalyst.getItem(0).is(AdventContent.PEPPERMINT_SHARD); }

	@Override public MenuType<?> getType() { return TYPE; }

	@Override public void slotsChanged(Container container) {
		withCatalyst(() -> super.slotsChanged(container));
	}

	@Override public void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe) {
		withCatalyst(() -> super.finishPlacingRecipe(level, recipe));
	}

	@Override protected Slot addResultSlot(Player player, int x, int y) {
		return addSlot(new ResultSlot(player, craftSlots, resultSlots, 0, x, y) {
			private boolean quickCraftUsedCatalyst;

			@Override protected void onQuickCraft(ItemStack stack, int count) {
				quickCraftUsedCatalyst = usesCatalyst();
				super.onQuickCraft(stack, count);
			}

			private boolean usesCatalyst() {
				var recipe = resultSlots.getRecipeUsed();
				return recipe != null && requiresBench(recipe.id().identifier());
			}

			@Override public void onTake(Player user, ItemStack stack) {
				boolean consumeCatalyst = quickCraftUsedCatalyst || usesCatalyst();
				quickCraftUsedCatalyst = false;
				withCatalyst(() -> super.onTake(user, stack));
				if (consumeCatalyst && !user.level().isClientSide()) {
					catalyst.removeItem(0, 1);
					slotsChanged(catalyst);
				}
			}
		});
	}

	private void withCatalyst(Runnable task) {
		boolean prior = CATALYST_AVAILABLE.get();
		CATALYST_AVAILABLE.set(catalyst != null && hasCatalyst());
		try { task.run(); }
		finally {
			if (prior) CATALYST_AVAILABLE.set(true);
			else CATALYST_AVAILABLE.remove();
		}
	}

	@Override public boolean stillValid(Player player) {
		return stillValid(access, player, AdventContent.WORKBENCH) && AdventSchedule.unlocked(player.level(), 4);
	}

	@Override public ItemStack quickMoveStack(Player player, int index) {
		if (index < 10) return super.quickMoveStack(player, index);
		Slot slot = getSlot(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack current = slot.getItem();
		ItemStack original = current.copy();
		boolean moved = index == CATALYST_SLOT ? moveItemStackTo(current, 10, 46, false)
				: current.is(AdventContent.PEPPERMINT_SHARD) && moveItemStackTo(current, CATALYST_SLOT, CATALYST_SLOT + 1, false);
		if (!moved) return index == CATALYST_SLOT ? ItemStack.EMPTY : super.quickMoveStack(player, index);
		if (current.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		return original;
	}

	@Override public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, catalyst));
	}
}
