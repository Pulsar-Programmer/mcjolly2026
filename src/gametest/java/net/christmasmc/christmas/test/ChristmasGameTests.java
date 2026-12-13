package net.christmasmc.christmas.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;

public class ChristmasGameTests {
	static {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (server instanceof GameTestServer) AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		});
	}

	private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

	@GameTest
	public void everyCalendarAdvancementLoads(GameTestHelper helper) {
		try (var stream = ChristmasMod.class.getResourceAsStream("/assets/xmasjolly26/advent_calendar.json");
				var reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
			var advancements = helper.getLevel().getServer().getAdvancements();
			int count = 0;
			for (var day : com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()) {
				for (var name : day.getAsJsonObject().get("advancements").getAsString().split(" ")) {
					helper.assertTrue(advancements.get(ChristmasMod.id(name)) != null, "Missing advancement xmasjolly26:" + name);
					count++;
				}
			}
			long loaded = advancements.getAllAdvancements().stream()
					.filter(holder -> holder.id().getNamespace().equals(ChristmasMod.MOD_ID)).count();
			helper.assertTrue(loaded == count, "Calendar lists " + count + " advancements but " + loaded + " loaded");
		} catch (java.io.IOException error) {
			throw new IllegalStateException(error);
		}
		helper.succeed();
	}

	@GameTest
	public void fullyTrimmedTree(GameTestHelper helper) {
		var player = mockPlayer(helper);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		placeBlock(helper, player, ModBlocks.CHRISTMAS_TREE, ORIGIN.below(), Direction.UP);
		var level = helper.getLevel();
		var ornaments = new ItemStack(ModBlocks.GOLD_ORNAMENT, 48);
		player.setItemInHand(InteractionHand.MAIN_HAND, ornaments);
		for (int tier = 0; tier < 3; tier++) {
			var pos = helper.absolutePos(ORIGIN.above(tier));
			for (var side : Direction.Plane.HORIZONTAL) {
				for (int i = 0; i < 4; i++) {
					helper.assertFalse(earned(player, "fully_trimmed"), "The tree is not full yet");
					var hit = new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false);
					player.gameMode.useItemOn(player, level, ornaments, InteractionHand.MAIN_HAND, hit);
				}
			}
		}
		helper.assertTrue(ornaments.isEmpty(), "All 48 ornaments should hang on the tree");
		helper.assertTrue(earned(player, "fully_trimmed"), "A full tree should earn Fully Trimmed");
		helper.succeed();
	}

	@GameTest
	public void newLeafNeedsNaughtinessFirst(GameTestHelper helper) {
		var player = mockPlayer(helper);
		net.christmasmc.christmas.advent.AdventEvents.reputation(player, 10);
		net.christmasmc.christmas.advent.AdventEvents.reputation(player, -10);
		helper.assertFalse(earned(player, "new_leaf"), "Dropping to zero without reaching 25 should not count");
		net.christmasmc.christmas.advent.AdventEvents.reputation(player, 30);
		helper.assertFalse(earned(player, "new_leaf"), "Reaching 25 is only half of A New Leaf");
		net.christmasmc.christmas.advent.AdventEvents.clearReputation(player);
		helper.assertTrue(earned(player, "new_leaf"), "Clearing Naughtiness after 25 should earn A New Leaf");
		helper.succeed();
	}

	@GameTest
	public void decorateAndBreakTree(GameTestHelper helper) {
		var player = mockPlayer(helper);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		placeBlock(helper, player, ModBlocks.CHRISTMAS_TREE, ORIGIN.below(), Direction.UP);
		for (int i = 0; i < 3; i++) helper.assertBlockPresent(ModBlocks.CHRISTMAS_TREE, ORIGIN.above(i));
		var level = helper.getLevel();
		var base = helper.absolutePos(ORIGIN);
		var red = new ItemStack(ModBlocks.RED_ORNAMENT, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, red);
		for (var side : List.of(Direction.NORTH, Direction.SOUTH)) {
			var hit = new BlockHitResult(Vec3.atCenterOf(base), side, base, false);
			player.gameMode.useItemOn(player, level, red, InteractionHand.MAIN_HAND, hit);
		}
		helper.assertTrue(red.isEmpty(), "Hanging two ornaments should consume both");
		var hit = new BlockHitResult(Vec3.atCenterOf(base), Direction.NORTH, base, false);
		var tree = helper.getBlockEntity(ORIGIN, ChristmasTreeBlockEntity.class);
		var blue = new ItemStack(ModBlocks.BLUE_ORNAMENT, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, blue);
		for (int i = 0; i < 2; i++) player.gameMode.useItemOn(player, level, blue, InteractionHand.MAIN_HAND, hit);
		var gold = new ItemStack(ModBlocks.GOLD_ORNAMENT, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, gold);
		for (int i = 0; i < 2; i++) player.gameMode.useItemOn(player, level, gold, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(tree.count(Direction.NORTH) == 4 && gold.getCount() == 1, "Fifth ornament must stay in hand");
		helper.assertTrue(tree.count(Direction.SOUTH) == 1, "Each side has a separate cluster");
		player.getInventory().setSelectedSlot(1);
		player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(tree.count(Direction.NORTH) == 3 && player.getInventory().countItem(ModBlocks.GOLD_ORNAMENT.asItem()) == 2,
				"Removing one ornament should return the last color added");
		helper.destroyBlock(ORIGIN.above());
		helper.assertBlockPresent(Blocks.AIR, ORIGIN);
		helper.assertBlockPresent(Blocks.AIR, ORIGIN.above(2));
		helper.assertItemEntityPresent(ModBlocks.CHRISTMAS_TREE.asItem(), ORIGIN, 3);
		helper.assertItemEntityPresent(ModBlocks.RED_ORNAMENT.asItem(), ORIGIN, 3);
		helper.assertItemEntityPresent(ModBlocks.BLUE_ORNAMENT.asItem(), ORIGIN, 3);
		helper.succeed();
	}

	@GameTest
	public void allOrnamentColorsOnTree(GameTestHelper helper) {
		var player = mockPlayer(helper);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		placeBlock(helper, player, ModBlocks.CHRISTMAS_TREE, ORIGIN.below(), Direction.UP);
		var level = helper.getLevel();
		var sides = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
		helper.assertTrue(ModBlocks.ORNAMENTS.size() == 17, "Expected 16 dyes and gold");
		for (int i = 0; i < ModBlocks.ORNAMENTS.size(); i++) {
			var pos = ORIGIN.above(i / 16);
			var base = helper.absolutePos(pos);
			var side = sides.get(i / 4 % 4);
			var hit = new BlockHitResult(Vec3.atCenterOf(base), side, base, false);
			var stack = new ItemStack(ModBlocks.ORNAMENTS.get(i));
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
			var tree = helper.getBlockEntity(pos, ChristmasTreeBlockEntity.class);
			helper.assertTrue(stack.isEmpty() && tree.color(side, i % 4) == i + 1, "Wrong tree color " + (i + 1));
		}
		helper.destroyBlock(ORIGIN.above(2));
		for (var ornament : ModBlocks.ORNAMENTS) helper.assertItemEntityPresent(ornament.asItem(), ORIGIN, 3);
		helper.succeed();
	}

	/** Every mob and the sleigh can be spawned without crashing. */
	@GameTest
	public void mobsSpawn(GameTestHelper helper) {
		helper.spawn(ModEntities.ELF, new BlockPos(1, 1, 1));
		helper.spawn(ModEntities.REINDEER, new BlockPos(3, 1, 3));
		helper.spawn(ModEntities.KRAMPUS, new BlockPos(5, 1, 5));
		helper.spawn(ModEntities.SLEIGH, new BlockPos(1, 1, 5));

		helper.succeedWhen(() -> {
			helper.assertEntityPresent(ModEntities.ELF);
			helper.assertEntityPresent(ModEntities.REINDEER);
			helper.assertEntityPresent(ModEntities.KRAMPUS);
			helper.assertEntityPresent(ModEntities.SLEIGH);
		});
	}

	/** Spawn items carry the entity type used when the player places them. */
	@GameTest
	public void spawnItemsTargetTheirEntities(GameTestHelper helper) {
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.ELF_SPAWN_EGG), ModEntities.ELF), "Elf egg should spawn an elf");
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.REINDEER_SPAWN_EGG), ModEntities.REINDEER), "Reindeer egg should spawn a reindeer");
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.KRAMPUS_SPAWN_EGG), ModEntities.KRAMPUS), "Krampus egg should spawn Krampus");
		helper.assertTrue(TypedEntityData.getType(new ItemStack(ModItems.SLEIGH)) == ModEntities.SLEIGH, "Sleigh item should place a sleigh");
		helper.succeed();
	}

	/** Our tag file lets saddles go on reindeer. */
	@GameTest
	public void reindeerTakesSaddle(GameTestHelper helper) {
		ReindeerEntity reindeer = helper.spawn(ModEntities.REINDEER, ORIGIN);
		helper.assertTrue(reindeer.is(EntityTypeTags.CAN_EQUIP_SADDLE), "Reindeer should be in #minecraft:can_equip_saddle");
		helper.succeed();
	}

	/** A present keeps what you put in it and drops it when broken. */
	@GameTest
	public void presentDropsContents(GameTestHelper helper) {
		helper.setBlock(ORIGIN, ModBlocks.RED_PRESENT);
		PresentBlockEntity present = helper.getBlockEntity(ORIGIN, PresentBlockEntity.class);
		present.setItem(0, new ItemStack(Items.DIAMOND));
		helper.assertTrue(!present.isEmpty(), "Present should hold the diamond");

		helper.destroyBlock(ORIGIN);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.DIAMOND, ORIGIN, 2.0));
	}

	/** Hot cocoa thaws a freezing mob and gives Regeneration. */
	@GameTest
	public void hotCocoaThaws(GameTestHelper helper) {
		Pig pig = helper.spawn(EntityTypes.PIG, ORIGIN);
		pig.addEffect(new MobEffectInstance(MobEffects.FREEZING, 100));
		pig.setTicksFrozen(100);

		ModItems.HOT_COCOA.finishUsingItem(new ItemStack(ModItems.HOT_COCOA), helper.getLevel(), pig);

		helper.assertTrue(!pig.hasEffect(MobEffects.FREEZING) && pig.getTicksFrozen() == 0, "Hot cocoa should clear freezing");
		helper.assertTrue(pig.hasEffect(MobEffects.REGENERATION), "Hot cocoa should give Regeneration");
		helper.succeed();
	}

	/** Candy cane gives Speed. */
	@GameTest
	public void candyCaneGivesSpeed(GameTestHelper helper) {
		Pig pig = helper.spawn(EntityTypes.PIG, ORIGIN);
		ModItems.CANDY_CANE.finishUsingItem(new ItemStack(ModItems.CANDY_CANE), helper.getLevel(), pig);
		helper.assertTrue(pig.hasEffect(MobEffects.SPEED), "Candy cane should give Speed");
		helper.succeed();
	}

	/** Every recipe file loaded. */
	@GameTest
	public void recipesLoad(GameTestHelper helper) {
		String[] recipes = {
				"candy_cane", "hot_cocoa", "gingerbread_cookie", "gingerbread_block", "gingerbread_stairs",
				"gingerbread_slab", "red_ornament", "green_ornament", "blue_ornament", "gold_ornament",
				"red_present", "green_present", "blue_present", "fairy_lights", "frost_sword", "sleigh"
		};

		for (String name : recipes) {
			var key = ResourceKey.create(Registries.RECIPE, ChristmasMod.id(name));
			helper.assertTrue(helper.getLevel().recipeAccess().byKey(key).isPresent(), "Missing recipe xmasjolly26:" + name);
		}

		var server = helper.getLevel().getServer();
		var christmasRecipes = server.getResourceManager().listResources("recipe",
				id -> id.getNamespace().equals(ChristmasMod.MOD_ID) && id.getPath().endsWith(".json"));
		for (var id : christmasRecipes.keySet()) {
			var path = id.getPath();
			var recipeId = id.withPath(path.substring("recipe/".length(), path.length() - ".json".length()));
			var key = ResourceKey.create(Registries.RECIPE, recipeId);
			helper.assertTrue(server.getRecipeManager().byKey(key).isPresent(), "Failed to load " + recipeId);
			helper.assertTrue(AdventSchedule.itemDay(recipeId) > 0,
					recipeId + " must be assigned an Advent day");
		}

		helper.succeed();
	}

	@GameTest
	public void holidayAdvancements(GameTestHelper helper) {
		ServerPlayer player = mockPlayer(helper);
		helper.assertFalse(earned(player, "root"), "An empty inventory should not unlock Christmas");
		player.getInventory().add(new ItemStack(ModItems.CANDY_CANE));
		player.containerMenu.broadcastChanges();
		helper.assertTrue(earned(player, "root"), "A festive item should unlock Christmas");

		ModItems.CANDY_CANE.finishUsingItem(new ItemStack(ModItems.CANDY_CANE), helper.getLevel(), player);
		helper.assertFalse(earned(player, "holiday_sampler"), "One treat should not complete the sampler");
		ModItems.HOT_COCOA.finishUsingItem(new ItemStack(ModItems.HOT_COCOA), helper.getLevel(), player);
		ModItems.GINGERBREAD_COOKIE.finishUsingItem(new ItemStack(ModItems.GINGERBREAD_COOKIE), helper.getLevel(), player);
		helper.assertTrue(earned(player, "holiday_sampler"), "All three treats should complete the sampler");

		for (Block block : List.of(ModBlocks.GINGERBREAD_BLOCK, ModBlocks.GINGERBREAD_STAIRS, ModBlocks.GINGERBREAD_SLAB,
				ModBlocks.RED_ORNAMENT, ModBlocks.GREEN_ORNAMENT, ModBlocks.BLUE_ORNAMENT, ModBlocks.GOLD_ORNAMENT)) {
			helper.setBlock(ORIGIN, Blocks.AIR);
			placeBlock(helper, player, block, ORIGIN.below(), Direction.UP);
		}
		helper.assertTrue(earned(player, "home_sweet_home"), "Placing all gingerbread shapes should count");
		helper.assertFalse(earned(player, "deck_the_halls"), "Ornaments alone should not complete Deck the Halls");
		helper.setBlock(ORIGIN, Blocks.AIR);
		placeBlock(helper, player, ModBlocks.FAIRY_LIGHTS, ORIGIN.west(), Direction.EAST);
		helper.assertTrue(earned(player, "deck_the_halls"), "Fairy lights should complete Deck the Halls");
		helper.succeed();
	}

	@GameTest
	public void presentAndElfAdvancements(GameTestHelper helper) {
		ServerPlayer player = mockPlayer(helper);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());

		BlockPos pos = helper.absolutePos(ORIGIN);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
		helper.setBlock(ORIGIN, Blocks.CHEST);
		player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
		helper.assertFalse(earned(player, "no_peeking"), "An ordinary chest should not count as a present");
		player.closeContainer();
		for (Block present : ModBlocks.PRESENTS.asList()) {
			helper.setBlock(ORIGIN, present);
			player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
			helper.assertTrue(earned(player, "no_peeking"), "Every present color should count");
			player.closeContainer();
			var advancement = player.level().getServer().getAdvancements().get(ChristmasMod.id("no_peeking"));
			player.getAdvancements().revoke(advancement, "open_present");
		}

		var elf = helper.spawn(ModEntities.ELF, ORIGIN.east());
		var trade = new ServerboundInteractPacket(elf.getId(), InteractionHand.MAIN_HAND, Vec3.ZERO, false);
		player.connection.handleInteract(trade);
		helper.assertFalse(earned(player, "workshop_currency"), "An empty-handed click should not count as a trade");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD));
		player.connection.handleInteract(trade);
		helper.assertTrue(earned(player, "workshop_currency"), "A successful elf trade should count");
		helper.succeed();
	}

	@GameTest
	public void reindeerSleighAndKrampusAdvancements(GameTestHelper helper) {
		ServerPlayer player = mockPlayer(helper);
		ReindeerEntity first = helper.spawn(ModEntities.REINDEER, ORIGIN);
		ReindeerEntity second = helper.spawn(ModEntities.REINDEER, ORIGIN.east());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_CARROT, 4));
		for (ReindeerEntity reindeer : List.of(first, second)) {
			player.interactOn(reindeer, InteractionHand.MAIN_HAND, Vec3.ZERO);
			player.interactOn(reindeer, InteractionHand.MAIN_HAND, Vec3.ZERO);
		}
		helper.assertTrue(earned(player, "reindeer_games"), "Taming a reindeer should count");
		first.spawnChildFromBreeding(helper.getLevel(), second);
		helper.assertTrue(earned(player, "a_new_recruit"), "Breeding reindeer should count");

		player.startRiding(first);
		helper.assertTrue(earned(player, "hoofing_it"), "Riding a reindeer should count");
		helper.assertFalse(earned(player, "sleigh_bells_ring"), "Riding a reindeer should not count as riding a sleigh");
		player.stopRiding();
		player.startRiding(helper.spawn(ModEntities.SLEIGH, ORIGIN.south()));
		helper.assertTrue(earned(player, "sleigh_bells_ring"), "Riding a sleigh should count");
		player.stopRiding();

		var krampus = helper.spawn(ModEntities.KRAMPUS, ORIGIN.south(2));
		krampus.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1000.0f);
		helper.assertTrue(earned(player, "coal_for_krampus"), "Defeating Krampus should count");
		var frostSword = helper.getLevel().recipeAccess().byKey(
				ResourceKey.create(Registries.RECIPE, ChristmasMod.id("frost_sword"))).orElseThrow();
		player.triggerRecipeCrafted(frostSword, List.of(new ItemStack(ModItems.KRAMPUS_CHAIN, 2), new ItemStack(Items.STICK)));
		helper.assertTrue(earned(player, "forged_in_frost"), "Crafting the Frost Sword recipe should count");
		helper.succeed();
	}

	@SuppressWarnings("removal")
	private static ServerPlayer mockPlayer(GameTestHelper helper) {
		// The in-level mock has the connection needed to open menus and handle interactions.
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 standing = helper.absoluteVec(Vec3.atBottomCenterOf(ORIGIN.south()));
		player.snapTo(standing.x, standing.y, standing.z, 0, 0);
		return player;
	}

	private static void placeBlock(GameTestHelper helper, ServerPlayer player, Block block, BlockPos support, Direction face) {
		helper.setBlock(support, Blocks.STONE);
		BlockPos pos = helper.absolutePos(support);
		ItemStack stack = new ItemStack(block);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
		helper.assertBlockPresent(block, support.relative(face));
	}

	private static boolean earned(ServerPlayer player, String name) {
		var advancement = player.level().getServer().getAdvancements().get(ChristmasMod.id(name));
		if (advancement == null) {
			throw new IllegalArgumentException("Missing advancement xmasjolly26:" + name);
		}
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}
}
