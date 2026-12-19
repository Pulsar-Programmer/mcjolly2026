package net.christmasmc.christmas.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.world.HolidayExploration;
import net.christmasmc.christmas.world.SleighCourse;

public class ExplorationGameTests {
	/** Runs with no saved override, so the day comes from the server's configured schedule. */
	private static void onSchedule(GameTestHelper helper, net.christmasmc.christmas.advent.AdventSettings schedule, Runnable action) {
		var server = helper.getLevel().getServer();
		var previous = AdventSchedule.settings();
		try {
			AdventSchedule.setOverride(server, -1);
			AdventSchedule.configure(schedule);
			action.run();
		} finally {
			AdventSchedule.configure(previous);
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
	}

	private static void onDay(GameTestHelper helper, int day, Runnable action) {
		var server = helper.getLevel().getServer();
		try {
			AdventSchedule.setOverride(server, day);
			action.run();
		} finally {
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
	}

	@GameTest
	public void landmarksGenerateAStartingPiece(GameTestHelper helper) {
		onDay(helper, 0, () -> checkWorldgen(helper));
		helper.succeed();
	}

	private static void checkWorldgen(GameTestHelper helper) {
		var level = helper.getLevel();
		var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		var generator = level.getChunkSource().getGenerator();
		var randomState = level.getChunkSource().randomState();
		for (String landmark : List.of("gingerbread_cabin", "sleigh_wreck", "frozen_lake_run",
				"krampus_hideout", "krampus_rex_arena", "reindeer_rescue", "holiday_village", "north_pole_outpost")) {
			var structure = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, ChristmasMod.id(landmark)));
			var start = structure.value().generate(structure, level.dimension(), level.registryAccess(), generator,
					generator.getBiomeSource(), randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED), randomState,
					level.getStructureTemplateManager(), level.getSeed(), ChunkPos.containing(helper.absolutePos(BlockPos.ZERO)),
					level, biome -> true);
			helper.assertTrue(!start.getPieces().isEmpty(), "Expected " + landmark + " to generate a starting piece");
		}
		var features = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		for (String ore : List.of("peppermint_ore", "permafrost_ore")) {
			features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, ChristmasMod.id(ore)));
		}
	}

	@GameTest
	public void permafrostDropsOnDayEight(GameTestHelper helper) {
		var level = helper.getLevel();
		var pos = helper.absolutePos(BlockPos.ZERO);
		var ore = AdventContent.PERMAFROST_ORE.defaultBlockState();
		var tool = new ItemStack(Items.IRON_PICKAXE);
		onDay(helper, 3, () -> helper.assertTrue(Block.getDrops(ore, level, pos, null, null, tool).isEmpty(),
				"Permafrost should yield nothing before day 4"));
		onDay(helper, 4, () -> {
			var drops = Block.getDrops(ore, level, pos, null, null, tool);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(AdventContent.PERMAFROST_ORE.asItem()),
					"Permafrost should drop on day 4");
		});
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:gingerbread_cabin")
	public void sealedPresentFollowsConfiguredSchedule(GameTestHelper helper) {
		var zone = java.time.ZoneId.of("UTC");
		var later = new net.christmasmc.christmas.advent.AdventSettings(false,
				java.time.LocalDate.now(zone).plusDays(30).atTime(10, 0), zone);
		var allOpen = new net.christmasmc.christmas.advent.AdventSettings(true, later.start(), zone);
		BlockPos gift = new BlockPos(6, 1, 5);
		var present = helper.getBlockEntity(gift, PresentBlockEntity.class);
		var player = playerAt(helper, gift.south());
		onSchedule(helper, later, () -> {
			helper.assertValueEqual(AdventSchedule.day(helper.getLevel().getServer()), 0, "A start date next month keeps the calendar closed");
			useBlock(helper, player, gift, ItemStack.EMPTY);
			helper.assertTrue(player.containerMenu == player.inventoryMenu && present.isEmpty(), "A moved start date must keep the gift sealed");
			helper.assertFalse(player.gameMode.destroyBlock(helper.absolutePos(gift)), "A moved start date must keep the gift unbreakable");
		});
		onSchedule(helper, allOpen, () -> {
			helper.assertValueEqual(AdventSchedule.day(helper.getLevel().getServer()), AdventSchedule.LAST_DAY, "all_open opens every day");
			useBlock(helper, player, gift, ItemStack.EMPTY);
			helper.assertTrue(present.countItem(ModItems.CANDY_CANE) == 4, "all_open should open the hidden present before its date");
		});
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:gingerbread_cabin")
	public void cabinHasShelterAndSupplies(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.ICICLE, new BlockPos(1, 3, 8));
		BlockPos barrel = new BlockPos(6, 1, 2);
		helper.assertBlockPresent(Blocks.BED.red(), new BlockPos(2, 1, 2));
		var loot = helper.getBlockEntity(barrel, BarrelBlockEntity.class).getLootTable();
		helper.assertTrue(ResourceKey.create(Registries.LOOT_TABLE, ChristmasMod.id("chests/gingerbread_cabin")).equals(loot),
				"Cabin barrel should use the supplies and explorer map loot table");
		BlockPos gift = new BlockPos(6, 1, 5);
		var present = helper.getBlockEntity(gift, PresentBlockEntity.class);
		var player = playerAt(helper, gift.south());
		onDay(helper, 0, () -> {
			useBlock(helper, player, gift, ItemStack.EMPTY);
			helper.assertTrue(player.containerMenu == player.inventoryMenu && present.isEmpty(), "Early use must leave the gift sealed");
			helper.assertTrue(present.getSlotsForFace(Direction.DOWN).length == 0, "No early hopper access");
			helper.assertFalse(player.gameMode.destroyBlock(helper.absolutePos(gift)), "Early mining must preserve the reward");
		});
		onDay(helper, 1, () -> {
			useBlock(helper, player, gift, ItemStack.EMPTY);
			helper.assertTrue(present.countItem(ModItems.CANDY_CANE) == 4, "Hidden candy should open on day 1");
			present.clearContent();
			player.closeContainer();
			useBlock(helper, player, gift, ItemStack.EMPTY);
			helper.assertTrue(present.isEmpty(), "A claimed present must not refill");
		});
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:sleigh_wreck")
	public void lostSackRequiresTheRightMapAndRewardsABell(GameTestHelper helper) {
		BlockPos barrel = new BlockPos(11, 3, 5);
		BlockPos wreck = helper.absolutePos(barrel);
		ServerPlayer player = playerAt(helper, barrel.south());
		ItemStack map = MapItem.create(helper.getLevel(), wreck.getX(), wreck.getZ(), (byte) 2, true, true);
		address(map, "lost_sack", wreck.east(100), wreck.west(50));
		useBlock(helper, player, barrel, map);
		helper.assertFalse(map.isEmpty(), "A map for a different wreck should be kept");
		helper.assertFalse(has(player, ModItems.LOST_SACK), "A map for a different wreck should not open the sack");

		address(map, "lost_sack", wreck, wreck.west(50));
		onDay(helper, 3, () -> {
			useBlock(helper, player, barrel, map);
			helper.assertFalse(map.isEmpty() || has(player, ModItems.LOST_SACK), "An early visit should keep the map");
		});
		useBlock(helper, player, barrel, map);
		helper.assertTrue(map.isEmpty(), "Opening the sack should consume its map");
		ItemStack sack = find(player, ModItems.LOST_SACK);
		helper.assertTrue(sack.is(ModItems.LOST_SACK), "The wreck barrel should award the sack");
		var elf = helper.spawn(ModEntities.ELF, barrel.south());
		useEntity(player, elf, sack);
		helper.assertTrue(sack.isEmpty() && has(player, ModItems.SLEIGH_BELL), "The elf should swap the sack for a bell");
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:holiday_village", padding = 36)
	public void treeLightsOnceAfterAllFourColors(GameTestHelper helper) {
		BlockPos bell = new BlockPos(12, 1, 14);
		BlockPos star = new BlockPos(12, 8, 9);
		BlockPos gift = new BlockPos(12, 1, 7);
		ServerPlayer player = playerAt(helper, bell.south());
		onDay(helper, 1, () -> {
			ItemStack early = new ItemStack(ModBlocks.RED_ORNAMENT);
			useBlock(helper, player, bell, early);
			helper.assertFalse(early.isEmpty(), "The tree should keep the player's ornament until day 2");
		});
		onDay(helper, 2, () -> {
			HolidayExploration.activateNearby(helper.getLevel(), player);
		});
		helper.findOneEntity(ModEntities.ELF);
		for (Block ornament : List.of(ModBlocks.RED_ORNAMENT, ModBlocks.GREEN_ORNAMENT, ModBlocks.BLUE_ORNAMENT)) {
			ItemStack stack = new ItemStack(ornament);
			useBlock(helper, player, bell, stack);
			helper.assertTrue(stack.isEmpty(), "The bell should hang the ornament");
		}
		ItemStack duplicate = new ItemStack(ModBlocks.RED_ORNAMENT);
		useBlock(helper, player, bell, duplicate);
		helper.assertFalse(duplicate.isEmpty(), "A duplicate ornament should stay in hand");
		helper.assertBlockPresent(Blocks.REDSTONE_LAMP, star);
		useBlock(helper, player, bell, new ItemStack(ModBlocks.GOLD_ORNAMENT));
		helper.assertBlockPresent(Blocks.OCHRE_FROGLIGHT, star);
		var present = helper.getBlockEntity(gift, PresentBlockEntity.class);
		helper.assertTrue(present.getItem(0).is(ModItems.CANDY_CANE), "The tree should leave a filled present");
		helper.setBlock(gift, Blocks.AIR);
		useBlock(helper, player, bell, ItemStack.EMPTY);
		helper.assertBlockPresent(Blocks.AIR, gift);
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:reindeer_rescue", padding = 36)
	public void rescuingAReindeerAwardsAndEquipsAHarness(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.PACKED_ICE_BRICK_WALL, new BlockPos(5, 1, 9));
		BlockPos nearElf = new BlockPos(6, 1, 10);
		ServerPlayer player = playerAt(helper, nearElf.south());
		var elf = helper.spawn(ModEntities.ELF, nearElf);
		onDay(helper, 2, () -> {
			HolidayExploration.activateNearby(helper.getLevel(), player);
			helper.assertEntityNotPresent(ModEntities.REINDEER);
		});
		onDay(helper, 3, () -> {
			HolidayExploration.activateNearby(helper.getLevel(), player);
			HolidayExploration.activateNearby(helper.getLevel(), player);
		});
		var reindeer = helper.findOneEntity(ModEntities.REINDEER);
		helper.assertTrue(reindeer.entityTags().contains(HolidayExploration.STRANDED_REINDEER), "Camp needs a stranded reindeer");
		useEntity(player, reindeer, new ItemStack(Items.GOLDEN_CARROT));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT));
		player.interactOn(elf, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertFalse(reindeer.entityTags().contains(HolidayExploration.STRANDED_REINDEER), "Elf should accept the rescued reindeer");
		ItemStack harness = find(player, ModItems.FESTIVE_HARNESS);
		helper.assertTrue(harness.is(ModItems.FESTIVE_HARNESS), "Rescue should award the harness");
		useEntity(player, reindeer, harness);
		helper.assertTrue(reindeer.getItemBySlot(EquipmentSlot.BODY).is(ModItems.FESTIVE_HARNESS),
				"The player can equip their tamed reindeer");
		useEntity(player, elf, new ItemStack(Items.CARROT));
		helper.assertFalse(has(player, ModItems.FESTIVE_HARNESS), "A rescued reindeer should count once");
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:krampus_rex_arena")
	public void arenaBellCallsRexOnceOnChristmas(GameTestHelper helper) {
		BlockPos bell = new BlockPos(20, 3, 35);
		BlockPos center = new BlockPos(20, 3, 20);
		// makeMockServerPlayerInLevel hardcodes Creative, which mobs cannot target.
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player,
				CommonListenerCookie.createInitial(player.getGameProfile(), false));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		player.setInvulnerableTime(0);
		moveTo(helper, player, bell.south());
		onDay(helper, AdventSchedule.LAST_DAY - 1, () -> {
			useBlock(helper, player, bell, ItemStack.EMPTY);
			helper.assertEntityNotPresent(AdventEntities.REX);
		});
		helper.setBlock(center, Blocks.STONE);
		useBlock(helper, player, bell, ItemStack.EMPTY);
		helper.assertEntityNotPresent(AdventEntities.REX);
		helper.setBlock(center, Blocks.AIR);
		useBlock(helper, player, bell, ItemStack.EMPTY);
		useBlock(helper, player, bell, ItemStack.EMPTY);
		var rex = helper.findOneEntity(AdventEntities.REX);
		helper.assertTrue(rex.blockPosition().equals(helper.absolutePos(center)),
				"Expected Rex at " + helper.absolutePos(center) + " but got " + rex.position());
		helper.assertTrue(rex.getTarget() == player, "Rex should target the bell ringer, got " + rex.getTarget());
		helper.assertEntityNotPresent(ModEntities.KRAMPUS);
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:krampus_hideout")
	public void hideoutBellSpawnsOneBossAndDropsAFilledPresent(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.ICICLE, new BlockPos(6, 4, 12));
		BlockPos bell = new BlockPos(7, 1, 3);
		ServerPlayer player = playerAt(helper, bell.south());
		onDay(helper, 4, () -> {
			useBlock(helper, player, bell, ItemStack.EMPTY);
			helper.assertEntityNotPresent(ModEntities.KRAMPUS);
		});
		onDay(helper, 5, () -> useBlock(helper, player, bell, ItemStack.EMPTY));
		useBlock(helper, player, bell, ItemStack.EMPTY);
		var boss = helper.findOneEntity(ModEntities.KRAMPUS);
		boss.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1000.0f);
		var drops = helper.getLevel().getEntities(EntityTypes.ITEM, boss.getBoundingBox().inflate(4),
				entity -> entity.getItem().is(ModBlocks.RED_PRESENT.asItem()));
		helper.assertTrue(drops.size() == 1, "A challenge kill should drop a stolen present");
		ItemStack gift = drops.getFirst().getItem();
		helper.assertTrue(gift.has(DataComponents.CONTAINER), "The stolen present should contain loot");
		drops.getFirst().discard();
		BlockPos place = new BlockPos(7, 1, 5);
		var pos = helper.absolutePos(place.below());
		player.setItemInHand(InteractionHand.MAIN_HAND, gift);
		player.gameMode.useItemOn(player, helper.getLevel(), gift, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		helper.assertTrue(helper.getBlockEntity(place, PresentBlockEntity.class).getItem(0).is(ModItems.GINGERBREAD_COOKIE),
				"Placing the stolen present should keep its contents");
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:frozen_lake_run")
	public void sleighCourseRequiresOrderedGatesAndRewardsBothRiders(GameTestHelper helper) {
		List<BlockPos> gates = List.of(new BlockPos(8, 1, 35), new BlockPos(8, 1, 25),
				new BlockPos(19, 1, 25), new BlockPos(19, 1, 14), new BlockPos(28, 1, 8));
		for (BlockPos gate : gates) {
			helper.assertBlockPresent(Blocks.CHISELED_PACKED_ICE, gate.below());
		}
		var sleigh = helper.spawn(ModEntities.SLEIGH, gates.getFirst());
		ServerPlayer driver = playerAt(helper, gates.getFirst().south());
		ServerPlayer navigator = playerAt(helper, gates.getFirst().south());
		helper.assertTrue(driver.startRiding(sleigh) && navigator.startRiding(sleigh), "Sleigh should seat two players");
		moveTo(helper, sleigh, gates.getFirst());
		var present = helper.getBlockEntity(new BlockPos(5, 1, 37), PresentBlockEntity.class);
		onDay(helper, 3, () -> {
			present.prepareLoot(helper.getLevel());
			helper.assertTrue(present.isEmpty(), "Course reward should stay sealed");
			helper.assertTrue(SleighCourse.start(helper.getLevel(), sleigh) == null, "Course opens on day 4");
		});
		onDay(helper, 4, () -> present.prepareLoot(helper.getLevel()));
		helper.assertTrue(present.countItem(ModItems.SLEIGH) == 1, "The course should supply a sleigh");
		helper.assertTrue(present.countItem(Items.ICE_CRYSTAL) == 2, "The course should supply two ice crystals");
		SleighCourse course = SleighCourse.start(helper.getLevel(), sleigh);
		helper.assertTrue(course != null, "The first gate should start the run");
		moveTo(helper, sleigh, gates.getLast());
		helper.assertTrue(course.tick(helper.getLevel(), sleigh, driver), "Skipping to the last gate should not finish");
		helper.assertFalse(has(driver, Items.BANNER.red()), "Skipping gates should not award the pennant");
		for (BlockPos gate : gates.subList(1, gates.size())) {
			moveTo(helper, sleigh, gate);
			boolean active = course.tick(helper.getLevel(), sleigh, driver);
			helper.assertTrue(active == !gate.equals(gates.getLast()), "Only the last ordered gate should finish");
		}
		helper.assertTrue(has(driver, Items.BANNER.red()) && has(navigator, Items.BANNER.red()), "Both riders should earn pennants");
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:north_pole_outpost", padding = 36)
	public void outpostOpensInPlace(GameTestHelper helper) {
		var level = helper.getLevel();
		var player = playerAt(helper, new BlockPos(6, 1, 6));
		var present = helper.getBlockEntity(new BlockPos(10, 1, 9), PresentBlockEntity.class);
		onDay(helper, 5, () -> {
			helper.assertBlockPresent(AdventContent.WRAPPER, new BlockPos(8, 1, 3));
			HolidayExploration.activateNearby(level, player);
			helper.assertEntityNotPresent(ModEntities.ELF);
			helper.assertEntityNotPresent(AdventEntities.NUTCRACKER);
			present.prepareLoot(level);
			helper.assertTrue(present.isEmpty() && present.sealed(), "Outpost reward opens on day 6");
		});
		onDay(helper, 6, () -> {
			HolidayExploration.activateNearby(level, player);
			HolidayExploration.activateNearby(level, player);
			helper.assertEntitiesPresent(ModEntities.ELF, 2);
			helper.assertEntitiesPresent(AdventEntities.NUTCRACKER, 1);
			present.prepareLoot(level);
			helper.assertFalse(present.isEmpty(), "The existing outpost should now contain loot");
		});
		helper.succeed();
	}

	@GameTest
	public void parcelPaysOnlyAtItsDestination(GameTestHelper helper) {
		BlockPos near = new BlockPos(2, 1, 2);
		var villager = helper.spawn(EntityTypes.VILLAGER, near);
		ServerPlayer player = playerAt(helper, near.south());
		ItemStack parcel = new ItemStack(ModItems.CHRISTMAS_PARCEL);
		address(parcel, "post", helper.absolutePos(near).east(400), helper.absolutePos(near));
		player.setItemInHand(InteractionHand.MAIN_HAND, parcel);
		var delivery = new ServerboundInteractPacket(villager.getId(), InteractionHand.MAIN_HAND, Vec3.ZERO, false);
		player.connection.handleInteract(delivery);
		helper.assertFalse(parcel.isEmpty(), "A villager outside the destination should not take the parcel");
		helper.assertFalse(has(player, Items.EMERALD), "The wrong village should not grant the reward");
		address(parcel, "post", helper.absolutePos(near), helper.absolutePos(near).west(400));
		onDay(helper, 1, () -> {
			player.connection.handleInteract(delivery);
			helper.assertFalse(parcel.isEmpty() || has(player, Items.EMERALD), "Post opens on day 2");
		});
		player.connection.handleInteract(delivery);
		helper.assertTrue(parcel.isEmpty() && has(player, Items.EMERALD) && has(player, ModItems.GINGERBREAD_COOKIE),
				"The destination should accept the parcel and pay the courier");
		helper.succeed();
	}

	private static void address(ItemStack stack, String kind, BlockPos destination, BlockPos departure) {
		CompoundTag tag = new CompoundTag();
		tag.putString("holiday_route", kind);
		tag.putLong("destination", destination.asLong());
		tag.putLong("departure", departure.asLong());
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	@SuppressWarnings("removal")
	private static ServerPlayer playerAt(GameTestHelper helper, BlockPos pos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		moveTo(helper, player, pos);
		return player;
	}

	private static void moveTo(GameTestHelper helper, Entity entity, BlockPos local) {
		Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(local));
		entity.snapTo(pos.x, pos.y, pos.z, 0, 0);
	}

	private static void useBlock(GameTestHelper helper, ServerPlayer player, BlockPos local, ItemStack stack) {
		BlockPos pos = helper.absolutePos(local);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static void useEntity(ServerPlayer player, Entity entity, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(entity, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static boolean has(ServerPlayer player, Item item) {
		return player.getInventory().contains(stack -> stack.is(item));
	}

	private static ItemStack find(ServerPlayer player, Item item) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(item)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}
}
