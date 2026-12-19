package net.christmasmc.christmas.test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventSettings;
import net.christmasmc.christmas.advent.AdventStorage;
import net.christmasmc.christmas.advent.ToymakerMenu;
import net.christmasmc.christmas.advent.GiftWrapperMenu;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModBlocks;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class AdventGameTests {
	private static final BlockPos POS = new BlockPos(2, 1, 2);

	@GameTest
	public void peppermintMiningAndSmeltingRespectOpeningDay(GameTestHelper helper) {
		var level = helper.getLevel();
		var server = level.getServer();
		var ore = AdventContent.PEPPERMINT_ORE.defaultBlockState();
		var pos = helper.absolutePos(POS);
		var pickaxe = new ItemStack(Items.IRON_PICKAXE);
		var crystal = new SingleRecipeInput(new ItemStack(AdventContent.PEPPERMINT_CRYSTAL));
		try {
			AdventSchedule.setOverride(server, 0);
			helper.assertTrue(Block.getDrops(ore, level, pos, null, null, pickaxe).isEmpty(), "Peppermint loot should be locked before day 1");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.SMELTING, crystal, level).isEmpty(), "Peppermint smelting should be locked before day 1");
			AdventSchedule.setOverride(server, 1);
			var loot = Block.getDrops(ore, level, pos, null, null, pickaxe);
			helper.assertTrue(loot.size() == 1 && loot.getFirst().is(AdventContent.PEPPERMINT_CRYSTAL), "Pickaxe should yield a crystal on day 1");
			helper.assertTrue(Block.getDrops(ore, level, pos, null, null, ItemStack.EMPTY).isEmpty(), "Bare hands should not yield crystals");
			var smelting = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, crystal, level).orElseThrow();
			helper.assertTrue(smelting.value().assemble(crystal).is(AdventContent.PEPPERMINT_SHARD), "Crystal should smelt into a shard");
		} finally {
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		helper.succeed();
	}

	@GameTest
	public void calendarAndRecipeGate(GameTestHelper helper) {
		var level = helper.getLevel();
		var server = level.getServer();
		for (int date = 12; date <= 31; date++) {
			int day = AdventSchedule.dayForDate(LocalDate.of(2026, 12, date), 2026);
			int expected = date < 19 ? 0 : Math.min(AdventSchedule.LAST_DAY, date - 18);
			helper.assertValueEqual(day, expected, "December " + date);
		}
		helper.assertValueEqual(AdventSchedule.dayForDateTime(LocalDateTime.of(2026, 12, 19, 9, 59), 2026), 0, "Before 10:00 on Dec 19");
		helper.assertValueEqual(AdventSchedule.dayForDateTime(LocalDateTime.of(2026, 12, 19, 10, 0), 2026), 1, "At 10:00 on Dec 19");
		helper.assertValueEqual(AdventSchedule.dayForDateTime(LocalDateTime.of(2026, 12, 20, 0, 0), 2026), 2, "Dec 20");
		helper.assertValueEqual(AdventSchedule.dayForDate(LocalDate.of(2027, 1, 1), 2026), AdventSchedule.LAST_DAY, "Post-event unlocks");
		var table = new ItemStack(Items.CRAFTING_TABLE);
		var coin = new ItemStack(AdventContent.WORKSHOP_COIN);
		var gingerbread = new ItemStack(ModBlocks.GINGERBREAD_BLOCK);
		var input = CraftingInput.of(2, 2, List.of(table, coin, gingerbread, ItemStack.EMPTY));
		var key = ResourceKey.create(Registries.RECIPE, ChristmasMod.id("toymakers_workbench"));
		try {
			AdventSchedule.setOverride(server, 1);
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level, key).isEmpty(),
					"Cached recipe lookup must also refuse the locked recipe");
			AdventSchedule.setOverride(server, 2);
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).isPresent(),
					"Recipe should open on its day");
			AdventSchedule.setOverride(server, 1);
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(),
					"Moving the server clock back should relock the recipe");
		} finally {
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		helper.succeed();
	}

	@GameTest
	public void configuredScheduleShiftsOrOpensEveryDay(GameTestHelper helper) {
		var utc = java.time.ZoneId.of("UTC");
		var shifted = new AdventSettings(false, LocalDateTime.of(2026, 12, 28, 18, 0), utc);
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2026, 12, 28, 17, 59)), 0, "Before the moved opening");
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2026, 12, 28, 18, 0)), 1, "At the moved opening");
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2026, 12, 29, 0, 0)), 2, "Next midnight");
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2027, 1, 1, 12, 0)), 5, "Across the new year");
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2027, 1, 3, 0, 0)), AdventSchedule.LAST_DAY, "Last day");
		helper.assertValueEqual(shifted.dayAt(LocalDateTime.of(2027, 3, 1, 0, 0)), AdventSchedule.LAST_DAY, "Stays open afterwards");
		helper.assertValueEqual(shifted.dateLabel(1), "December 28", "Day 1 label");
		helper.assertValueEqual(shifted.dateLabel(5), "January 1", "Day 5 label");
		helper.assertValueEqual(AdventSettings.forYear(2026).dateLabel(AdventSchedule.LAST_DAY), "December 25", "Default last day");

		var open = new AdventSettings(true, LocalDateTime.of(2099, 1, 1, 0, 0), utc);
		helper.assertValueEqual(open.dayAt(LocalDateTime.of(2026, 1, 1, 0, 0)), AdventSchedule.LAST_DAY, "all_open ignores dates");

		var defaults = AdventSettings.defaults();
		var properties = new java.util.Properties();
		helper.assertValueEqual(AdventSettings.parse(properties, defaults), defaults, "An empty file keeps the default schedule");
		properties.setProperty("mode", " ALL_OPEN ");
		var parsed = AdventSettings.parse(properties, defaults);
		helper.assertTrue(parsed.allOpen() && parsed.start().equals(defaults.start()), "mode alone switches to all_open");
		properties.setProperty("mode", "daily");
		properties.setProperty("start_date", "2027-01-05");
		properties.setProperty("start_hour", "7");
		properties.setProperty("timezone", "Europe/London");
		helper.assertValueEqual(AdventSettings.parse(properties, defaults),
				new AdventSettings(false, LocalDateTime.of(2027, 1, 5, 7, 0), java.time.ZoneId.of("Europe/London")), "Every key is read");
		for (String[] bad : new String[][] {{"mode", "weekly"}, {"start_hour", "24"}, {"start_date", "Dec 19"}, {"timezone", "Mars/Olympus"}}) {
			var broken = new java.util.Properties();
			broken.setProperty(bad[0], bad[1]);
			boolean rejected = false;
			try {
				AdventSettings.parse(broken, defaults);
			} catch (IllegalArgumentException | java.time.DateTimeException expected) {
				// The loader logs this and falls back to the defaults.
				rejected = true;
			}
			helper.assertTrue(rejected, bad[0] + "=" + bad[1] + " should be rejected");
		}

		try {
			var dir = java.nio.file.Files.createTempDirectory("xmasjolly26-config");
			var file = dir.resolve(AdventSettings.FILE);
			helper.assertValueEqual(AdventSettings.load(file), defaults, "A missing file loads the defaults");
			helper.assertTrue(java.nio.file.Files.exists(file), "A missing file is written with the defaults");
			AdventSettings.write(file, shifted);
			helper.assertValueEqual(AdventSettings.load(file), shifted, "A written file reads back the same schedule");
			java.nio.file.Files.writeString(file, "mode=sometimes\n");
			helper.assertValueEqual(AdventSettings.load(file), defaults, "A broken file falls back to the defaults");
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}

		var server = helper.getLevel().getServer();
		var level = helper.getLevel();
		var previous = AdventSchedule.settings();
		var input = CraftingInput.of(2, 2, List.of(new ItemStack(Items.CRAFTING_TABLE), new ItemStack(AdventContent.WORKSHOP_COIN),
				new ItemStack(ModBlocks.GINGERBREAD_BLOCK), ItemStack.EMPTY));
		try {
			AdventSchedule.setOverride(server, -1);
			AdventSchedule.configure(new AdventSettings(false, java.time.LocalDate.now(utc).minusDays(1).atStartOfDay(), utc));
			helper.assertValueEqual(AdventSchedule.day(server), 2, "A start date yesterday makes today day 2");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).isPresent(), "Day 2 recipes open");
			helper.assertFalse(AdventSchedule.unlocked(level, 3), "Day 3 stays locked");
			AdventSchedule.configure(new AdventSettings(false, java.time.LocalDate.now(utc).plusDays(10).atStartOfDay(), utc));
			helper.assertValueEqual(AdventSchedule.day(server), 0, "A start date ahead closes the calendar");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(), "Recipes relock before the start");
			AdventSchedule.configure(open);
			helper.assertTrue(AdventSchedule.unlocked(level, AdventSchedule.LAST_DAY), "all_open unlocks the last day");
			AdventSchedule.setOverride(server, 1);
			helper.assertValueEqual(AdventSchedule.day(server), 1, "An operator's /christmas day still wins over the setting");
		} finally {
			AdventSchedule.configure(previous);
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		helper.succeed();
	}

	@GameTest
	public void adminsCanMoveCalendarDoorsToOtherDays(GameTestHelper helper) {
		var defaults = AdventSettings.defaults();
		for (int door = 1; door <= AdventSchedule.LAST_DAY; door++)
			helper.assertValueEqual(defaults.doorDay(door), door, "Door " + door + " opens on its own day by default");
		var moved = defaults.withDoor(5, 2).withDoor(2, 6);
		helper.assertTrue(moved.doorDay(5) == 2 && moved.doorDay(2) == 6 && moved.doorDay(1) == 1, "withDoor moves only that door");
		helper.assertValueEqual(moved.withDefaultDoors(), defaults, "Resetting doors restores the defaults");

		var properties = new java.util.Properties();
		properties.setProperty("door.5", "2");
		properties.setProperty("door.3", "0");
		var parsed = AdventSettings.parse(properties, defaults);
		helper.assertTrue(parsed.doorDay(5) == 2 && parsed.doorDay(3) == 0 && parsed.doorDay(4) == 4, "door.N keys are read");
		for (String bad : new String[] {"8", "-1", "soon"}) {
			var broken = new java.util.Properties();
			broken.setProperty("door.1", bad);
			boolean rejected = false;
			try {
				AdventSettings.parse(broken, defaults);
			} catch (IllegalArgumentException expected) {
				rejected = true;
			}
			helper.assertTrue(rejected, "door.1=" + bad + " should be rejected");
		}
		try {
			var file = java.nio.file.Files.createTempDirectory("xmasjolly26-doors").resolve(AdventSettings.FILE);
			AdventSettings.write(file, moved);
			helper.assertValueEqual(AdventSettings.load(file), moved, "Moved doors are saved and read back");
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}

		var server = helper.getLevel().getServer();
		var level = helper.getLevel();
		var previous = AdventSchedule.settings();
		var bench = CraftingInput.of(2, 2, List.of(new ItemStack(Items.CRAFTING_TABLE), new ItemStack(AdventContent.WORKSHOP_COIN),
				new ItemStack(ModBlocks.GINGERBREAD_BLOCK), ItemStack.EMPTY));
		var commands = server.getCommands();
		var source = server.createCommandSourceStack().withSuppressedOutput();
		try {
			AdventSchedule.configure(moved);
			AdventSchedule.setOverride(server, 2);
			helper.assertTrue(AdventSchedule.unlocked(level, 5), "Door 5, Krampus, opens on day 2 once moved there");
			helper.assertTrue(AdventSchedule.unlocked(level, AdventSchedule.itemDay(ChristmasMod.id("frost_sword"))),
					"Door 5 items follow their door");
			helper.assertFalse(AdventSchedule.unlocked(level, 2), "Door 2 waits for day 6 once moved there");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, bench, level).isEmpty(),
					"The workbench recipe follows door 2 to day 6");
			helper.assertValueEqual(AdventSchedule.titlesOpening(2), AdventSchedule.title(5), "Day 2 announces the moved door");
			helper.assertValueEqual(AdventSchedule.titlesOpening(5), "No new doors", "Day 5 has nothing left to open");
			AdventSchedule.setOverride(server, 6);
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, bench, level).isPresent(),
					"The workbench recipe opens on door 2's new day");

			commands.performPrefixedCommand(source, "christmas door 3 0");
			helper.assertValueEqual(AdventSchedule.openDay(3), 0, "/christmas door moves a door");
			AdventSchedule.setOverride(server, 0);
			helper.assertTrue(AdventSchedule.unlocked(level, 3), "A door on day 0 is open before the event starts");
			helper.assertFalse(AdventSchedule.unlocked(level, 1), "Other doors stay shut on day 0");
			commands.performPrefixedCommand(source, "christmas door reset");
			helper.assertValueEqual(AdventSchedule.settings().doors(), AdventSettings.defaultDoors(), "/christmas door reset restores every door");
		} finally {
			AdventSchedule.update(previous);
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		helper.succeed();
	}

	@SuppressWarnings("removal")
	@GameTest
	public void toymakerCatalystIsRequiredAndConsumed(GameTestHelper helper) {
		var level = helper.getLevel();
		helper.setBlock(POS, AdventContent.WORKBENCH);
		var player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(POS.south())), 0, 0);
		helper.useBlock(POS, player);
		helper.assertTrue(player.containerMenu instanceof ToymakerMenu, "Workbench should open its crafting menu");
		var menu = (ToymakerMenu) player.containerMenu;
		ItemStack ore = new ItemStack(AdventContent.PERMAFROST_ORE, 2);
		var input = CraftingInput.of(1, 1, List.of(ore));
		helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(),
				"The vanilla grid and Crafter must not alloy Cryo-Ingots");
		menu.getInputGridSlots().getFirst().set(ore);
		helper.assertTrue(menu.getResultSlot().getItem().isEmpty(), "An empty catalyst slot must not produce an ingot");
		menu.slots.getLast().set(new ItemStack(AdventContent.PEPPERMINT_SHARD));
		helper.assertTrue(menu.getResultSlot().getItem().is(AdventContent.CRYO_INGOT), "Catalyzed ore should yield an ingot");
		menu.quickMoveStack(player, 0);
		helper.assertTrue(menu.slots.getLast().getItem().isEmpty(), "Shift-crafting should consume the catalyst");
		helper.assertTrue(menu.getResultSlot().getItem().isEmpty(), "A second output must wait for a new catalyst");
		helper.assertTrue(player.getInventory().countItem(AdventContent.CRYO_INGOT) == 1, "Exactly one ingot should be awarded");
		player.closeContainer();
		helper.succeed();
	}

	@SuppressWarnings("removal")
	@GameTest
	public void manualGiftWrapping(GameTestHelper helper) {
		helper.setBlock(POS, AdventContent.WRAPPER);
		var machine = helper.getBlockEntity(POS, PresentBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(POS.south())), 0, 0);
		helper.useBlock(POS, player);
		helper.assertTrue(player.containerMenu instanceof GiftWrapperMenu, "Wrapper must open its own menu");
		var menu = (GiftWrapperMenu) player.containerMenu;
		var paper = new ItemStack(AdventContent.GOLD_WRAPPING_PAPER, 2);
		helper.assertFalse(machine.canPlaceItemThroughFace(0, paper, Direction.UP), "Paper cannot clog the gift input");
		helper.assertFalse(menu.getSlot(1).mayPlace(paper), "Output is take-only");
		player.getInventory().setItem(9, paper);
		menu.quickMoveStack(player, 27);
		helper.assertTrue(machine.getItem(2).getCount() == 2, "Shift-click should stock the paper slot");
		helper.assertFalse(menu.wrap(player, ""), "No empty presents");
		machine.setItem(0, new ItemStack(Items.COOKIE, 8));
		machine.setItem(26, new ItemStack(Items.DIAMOND, 3));
		player.getInventory().setItem(0, new ItemStack(AdventContent.WRAPPING_PAPERS.purple()));
		helper.assertTrue(menu.preview().is(AdventContent.GOLDEN_PRESENT.asItem()), "Paper slot overrides inventory color");
		helper.assertTrue(menu.wrap(player, " GiftRecipient "), "Manual wrapping needs no power");
		var result = machine.getItem(1);
		helper.assertValueEqual(result.get(DataComponents.CUSTOM_NAME).getString(), "GiftRecipient", "Display name");
		helper.assertValueEqual(result.get(AdventStorage.RECIPIENT), "GiftRecipient", "Recipient lock");
		var contents = result.get(DataComponents.CONTAINER).itemCopies().toList();
		helper.assertTrue(contents.size() == 2 && contents.get(0).getCount() == 8 && contents.get(1).getCount() == 3,
				"Keep both stacks and their counts");
		helper.assertFalse(menu.getSlot(0).mayPlace(result), "Cannot nest filled presents");
		machine.setItem(0, new ItemStack(Items.COOKIE));
		helper.assertFalse(menu.wrap(player, ""), "Do not overwrite an unclaimed gift");
		helper.assertTrue(machine.getItem(2).getCount() == 1 && machine.getItem(26).isEmpty(), "Use exactly one sheet");
		menu.quickMoveStack(player, 1);
		helper.assertTrue(player.getInventory().countItem(AdventContent.GOLDEN_PRESENT.asItem()) == 1, "Collect wrapped gift");
		helper.assertTrue(menu.wrap(player, "Happy Holidays"), "Allow a public label");
		helper.assertFalse(machine.getItem(1).has(AdventStorage.RECIPIENT), "Public labels must not lock gifts");
		player.closeContainer();
		helper.succeed();
	}

	@GameTest
	public void frostedSugarAcceptsIceAndSnow(GameTestHelper helper) {
		var level = helper.getLevel();
		for (Item ice : List.of(Items.ICE, Items.SNOWBALL, Items.ICE_BALL, Items.ICE_CRYSTAL)) {
			var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.SUGAR), new ItemStack(ice)));
			var result = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow()
					.value().assemble(input);
			helper.assertTrue(result.is(AdventContent.FROSTED_SUGAR) && result.getCount() == 2, "Wrong frosting for " + ice);
		}
		helper.succeed();
	}

	@GameTest
	public void matchingWrappingRecipes(GameTestHelper helper) {
		helper.setBlock(POS, AdventContent.WRAPPER);
		var machine = helper.getBlockEntity(POS, PresentBlockEntity.class);
		for (DyeColor color : DyeColor.values()) {
			checkWrapping(helper, machine, Items.DYE.pick(color), AdventContent.WRAPPING_PAPERS.pick(color), ModBlocks.PRESENTS.pick(color));
		}
		checkWrapping(helper, machine, Items.GOLD_INGOT, AdventContent.GOLD_WRAPPING_PAPER, AdventContent.GOLDEN_PRESENT);
		helper.succeed();
	}

	private static void checkWrapping(GameTestHelper helper, PresentBlockEntity machine, Item dye, Item paper, Block present) {
		var level = helper.getLevel();
		var sheets = CraftingInput.of(2, 2, List.of(new ItemStack(Items.PAPER), new ItemStack(Items.PAPER),
				new ItemStack(dye), new ItemStack(AdventContent.FROSTED_SUGAR)));
		var result = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, sheets, level).orElseThrow()
				.value().assemble(sheets);
		helper.assertTrue(result.is(paper) && result.getCount() == 4, "Wrong paper for " + dye);
		var gift = CraftingInput.of(3, 1, List.of(result, new ItemStack(AdventContent.RIBBON), new ItemStack(Items.CHEST)));
		var crafted = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, gift, level).orElseThrow()
				.value().assemble(gift);
		helper.assertTrue(crafted.is(present.asItem()) && AdventStorage.isGift(crafted), "Wrong gift for " + paper);
		helper.assertTrue(machine.canPlaceItemThroughFace(GiftWrapperMenu.PAPER, result, Direction.UP), "Hopper rejected " + paper);
		machine.setItem(GiftWrapperMenu.PAPER, result);
		machine.setItem(0, new ItemStack(Items.COOKIE));
		GiftWrapperMenu.wrapPowered(machine);
		helper.assertTrue(machine.removeItemNoUpdate(GiftWrapperMenu.OUTPUT).is(present.asItem()), "Wrong wrapper output for " + paper);
	}

	@GameTest
	public void shortPulseWrapsWholeGrid(GameTestHelper helper) {
		helper.setBlock(POS, AdventContent.WRAPPER);
		var machine = helper.getBlockEntity(POS, PresentBlockEntity.class);
		machine.setItem(3, new ItemStack(Items.COOKIE, 8));
		machine.setItem(26, new ItemStack(Items.DIAMOND, 3));
		machine.setItem(GiftWrapperMenu.PAPER, new ItemStack(AdventContent.WRAPPING_PAPERS.cyan(), 2));
		helper.pulseRedstone(POS.east(), 3);
		helper.runAfterDelay(5, () -> {
			var gift = machine.getItem(GiftWrapperMenu.OUTPUT);
			helper.assertTrue(gift.is(ModBlocks.PRESENTS.cyan().asItem()), "Short pulse should wrap even with first slot empty");
			var contents = gift.get(DataComponents.CONTAINER).itemCopies().toList();
			helper.assertTrue(contents.size() == 2 && contents.getFirst().getCount() == 8 && contents.getLast().getCount() == 3,
					"Powered wrapping should preserve every stack");
			helper.assertTrue(machine.getItem(GiftWrapperMenu.PAPER).getCount() == 1, "Consume one sheet per gift");
			helper.succeed();
		});
	}

	@SuppressWarnings("removal")
	@GameTest
	public void recipientLocksAndConveyorKeepsContents(GameTestHelper helper) {
		helper.setBlock(POS, AdventContent.GOLDEN_PRESENT);
		var present = helper.getBlockEntity(POS, PresentBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		present.setRecipient("OtherPlayer");
		helper.assertFalse(present.canOpen(player), "A different player must not open the gift");
		helper.assertTrue(present.getSlotsForFace(Direction.DOWN).length == 0, "A hopper cannot extract a locked gift");
		present.setRecipient(player.getGameProfile().name().toUpperCase(java.util.Locale.ROOT));
		helper.assertTrue(present.canOpen(player), "Recipient lookup should ignore name casing");
		helper.assertValueEqual(present.getContainerSize(), 54, "Golden present capacity");

		BlockPos wrapper = POS.east();
		helper.setBlock(wrapper, AdventContent.WRAPPER);
		helper.setBlock(wrapper.east(), Blocks.REDSTONE_BLOCK);
		var machine = helper.getBlockEntity(wrapper, PresentBlockEntity.class);
		machine.setItem(0, new ItemStack(Items.DIAMOND, 5));
		machine.setItem(2, new ItemStack(AdventContent.GOLD_WRAPPING_PAPER));
		machine.tickAdventStorage(helper.getLevel());
		var wrapped = machine.getItem(1);
		helper.assertTrue(wrapped.is(AdventContent.GOLDEN_PRESENT.asItem()), "Powered wrapper should produce a present");
		var contents = wrapped.get(DataComponents.CONTAINER);
		helper.assertTrue(contents != null && contents.copyOne().getCount() == 5, "Wrapping should preserve the full stack");
		helper.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(2).isEmpty(), "Inputs should be consumed once");
		helper.succeed();
	}

	@SuppressWarnings("removal")
	@GameTest
	public void anvilAssignsRecipientAndSantaTrades(GameTestHelper helper) {
		var player = helper.makeMockServerPlayerInLevel();
		var level = helper.getLevel();
		helper.setBlock(POS, Blocks.ANVIL);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		player.giveExperienceLevels(4);

		var menu = new net.minecraft.world.inventory.AnvilMenu(1, player.getInventory(),
				net.minecraft.world.inventory.ContainerLevelAccess.create(level, helper.absolutePos(POS)));
		menu.getSlot(0).set(new ItemStack(AdventContent.GOLDEN_PRESENT));
		menu.setItemName("GiftRecipient");
		ItemStack named = menu.getSlot(2).getItem();
		helper.assertTrue(named.is(AdventContent.GOLDEN_PRESENT.asItem()), "Anvil should create a renamed present");
		helper.assertValueEqual(named.get(AdventStorage.RECIPIENT), "GiftRecipient", "Recipient component");
		menu.removed(player);

		var santa = helper.spawn(AdventEntities.SANTA, POS.east());
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(AdventContent.WORKSHOP_COIN, 16));
		int presentsBefore = player.getInventory().countItem(AdventContent.GOLDEN_PRESENT.asItem());
		player.interactOn(santa, net.minecraft.world.InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(player.getInventory().countItem(AdventContent.WORKSHOP_COIN) == 0, "Santa accepts exactly sixteen Workshop Coins");
		helper.assertTrue(AdventSchedule.earned(player, "believe"), "Speaking to Santa should earn Believe");
		helper.assertTrue(player.getInventory().countItem(AdventContent.GOLDEN_PRESENT.asItem()) == presentsBefore + 1,
				"Santa's trade delivers a gift");
		helper.succeed();
	}

	@GameTest
	public void finaleMobsAndOutpostTemplateLoad(GameTestHelper helper) {
		helper.spawn(AdventEntities.SANTA, POS);
		helper.spawn(AdventEntities.NUTCRACKER, POS.east());
		helper.spawn(AdventEntities.GINGERBREAD_GOLEM, POS.south());
		helper.spawn(AdventEntities.REX, POS.west());
		var level = helper.getLevel();
		var template = level.getServer().getStructureTemplateManager().get(ChristmasMod.id("north_pole_outpost"));
		helper.assertTrue(template.isPresent(), "Outpost NBT must load");
		helper.assertValueEqual(template.orElseThrow().getSize().getX(), 13, "Outpost width");
		helper.assertEntityPresent(AdventEntities.SANTA);
		helper.assertEntityPresent(AdventEntities.REX);
		helper.succeed();
	}
}
