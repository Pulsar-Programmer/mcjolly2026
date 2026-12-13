package net.christmasmc.christmas.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventDecor;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventEvents;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.WishCatalog;
import net.christmasmc.christmas.advent.WishMenu;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AdventInteractionGameTests {
	private static final BlockPos POS = new BlockPos(3, 1, 3);
	private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

	@GameTest
	public void frostbiteKeepsItsBottleAndSplashesAtImpact(GameTestHelper helper) {
		var player = player(helper);
		player.setXRot(90);
		helper.setBlock(POS.south().below(), Blocks.STONE);
		var nearby = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS);
		var distant = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.north(2).west(2));
		distant.setNoGravity(true);
		distant.setPos(distant.position().add(0, 8, 0));
		var bottle = AdventContent.FROSTBITE_POTION.getDefaultInstance();
		bottle.set(DataComponents.CUSTOM_NAME, Component.literal("Deep Freeze"));
		var expected = bottle.copy();
		player.setItemInHand(HAND, bottle);
		player.gameMode.useItem(player, helper.getLevel(), bottle, HAND);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "Survival should consume the bottle");
		var shots = helper.getEntities(EntityTypes.SPLASH_POTION);
		helper.assertValueEqual(shots.size(), 1, "Thrown splash potions");
		var shot = shots.getFirst();
		helper.assertTrue(ItemStack.matches(expected, shot.getItem()), "Flight should preserve the named Frostbite bottle");
		helper.succeedWhen(() -> {
			helper.assertTrue(shot.isRemoved(), "The bottle should break on the ground");
			helper.assertTrue(nearby.hasEffect(MobEffects.SLOWNESS) && nearby.hasEffect(MobEffects.FREEZING) && nearby.getTicksFrozen() > 0,
					"The splash should slow and freeze nearby mobs");
			helper.assertValueEqual(nearby.getEffect(MobEffects.SLOWNESS).getAmplifier(), 3, "Splash should apply Slowness IV");
			helper.assertTrue(nearby.getEffect(MobEffects.FREEZING).getDuration() >= 390, "Freezing should last 20 seconds");
			helper.assertTrue(nearby.getTicksFrozen() >= nearby.getTicksRequiredToFreeze(), "Targets should freeze immediately");
			helper.assertTrue(nearby.getHealth() <= nearby.getMaxHealth() - 8, "Splash should deal at least 8 damage on impact");
			helper.assertFalse(player.hasEffect(MobEffects.SLOWNESS), "The thrower should be safe");
			helper.assertFalse(distant.hasEffect(MobEffects.SLOWNESS), "The splash should have a limited radius");
		});
	}

	@GameTest
	public void chainGrapplePullsMobAfterTurning(GameTestHelper helper) {
		var player = player(helper);
		var cow = helper.spawnWithNoFreeWill(EntityTypes.COW, POS.north(2));
		double startDistance = cow.distanceToSqr(player);
		hold(player, AdventContent.CHAIN_GRAPPLE, 1);
		player.setOldPosAndRot();
		player.setYRot(180);
		player.setXRot(12);
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), HAND);

		helper.assertTrue(cow.hasEffect(MobEffects.SLOWNESS), "The grapple should chill the mob in the player's current aim");
		helper.succeedWhen(() -> helper.assertTrue(cow.distanceToSqr(player) < startDistance - 1,
				"The grapple should move the mob toward the player"));
	}

	@GameTest
	public void icicleBowChargesAndKeepsItsFrostEffect(GameTestHelper helper) {
		var player = player(helper);
		hold(player, AdventContent.ICICLE_BOW, 1);
		var bow = player.getMainHandItem();
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 2));
		for (int ticks : new int[] {10, 20}) {
			bow.use(helper.getLevel(), player, HAND);
			helper.assertTrue(player.isUsingItem(), "Drawing the Icicle Bow should start item use");
			bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration(player) - ticks);
			player.stopUsingItem();
			var arrows = helper.getEntities(EntityTypes.ARROW);
			helper.assertValueEqual(arrows.size(), 1, "Arrows released");
			var arrow = arrows.getFirst();
			helper.assertTrue(arrow.isCritArrow() == (ticks == 20), "Only full draw should be critical");
			helper.assertTrue(arrow.entityTags().contains("christmas.icicle"), "Arrow should retain frost effects");
			arrow.discard();
		}
		helper.assertTrue(player.getOffhandItem().isEmpty(), "Each shot should consume one arrow");
		helper.succeed();
	}

	@GameTest
	public void gingerbreadDropsMatchDoorAndSlabStates(GameTestHelper helper) {
		var tool = new ItemStack(Items.IRON_AXE);
		var level = helper.getLevel();
		var slab = ModBlocks.GINGERBREAD_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE);
		var drops = Block.getDrops(slab, level, helper.absolutePos(POS), null, null, tool);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModBlocks.GINGERBREAD_SLAB.asItem())
				&& drops.getFirst().getCount() == 2, "A double slab should drop two slabs");
		var door = AdventContent.GINGERBREAD_DOOR.defaultBlockState();
		helper.assertTrue(Block.getDrops(door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
				level, helper.absolutePos(POS), null, null, tool).isEmpty(), "A door should drop only from its lower half");
		helper.assertValueEqual(Block.getDrops(door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER),
				level, helper.absolutePos(POS), null, null, tool).size(), 1, "Lower door half drop");
		helper.succeed();
	}

	@GameTest
	public void bossesDropTheirAdventRewards(GameTestHelper helper) {
		var level = helper.getLevel();
		var server = level.getServer();
		var attacker = player(helper);
		try {
			AdventSchedule.setOverride(server, 4);
			var early = helper.spawnWithNoFreeWill(ModEntities.KRAMPUS, POS.west());
			early.hurtServer(level, attacker.damageSources().playerAttack(attacker), 1000);
			helper.assertItemEntityNotPresent(ModItems.KRAMPUS_CHAIN, POS.west(), 1);
			AdventSchedule.setOverride(server, 5);
			var krampus = helper.spawnWithNoFreeWill(ModEntities.KRAMPUS, POS);
			krampus.hurtServer(level, attacker.damageSources().playerAttack(attacker), 1000);
			int chains = helper.getEntities(EntityTypes.ITEM).stream()
					.filter(drop -> drop.getItem().is(ModItems.KRAMPUS_CHAIN))
					.mapToInt(drop -> drop.getItem().getCount()).sum();
			helper.assertTrue(chains >= 2 && chains <= 3, "Krampus should drop two or three chains, got " + chains);
			helper.assertItemEntityPresent(AdventContent.CURSED_COAL, POS, 1);
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
			var rex = helper.spawnWithNoFreeWill(AdventEntities.REX, POS.east());
			rex.hurtServer(level, attacker.damageSources().playerAttack(attacker), 1000);
			helper.assertItemEntityPresent(AdventContent.GOLDEN_BELL, POS.east(), 1);
		} finally {
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		helper.succeed();
	}

	@GameTest
	public void icingAndGumdrop(GameTestHelper helper) {
		var player = player(helper);
		helper.setBlock(POS, ModBlocks.GINGERBREAD_BLOCK);
		hold(player, AdventContent.PIPING_BAG, 1);
		for (int icing : List.of(1, 2, 0)) {
			click(helper, player, POS, Direction.UP);
			helper.assertBlockProperty(POS, AdventDecor.ICING, icing);
		}
		helper.setBlock(POS.east(), AdventContent.GUMDROP);
		float health = player.getHealth();
		AdventContent.GUMDROP.fallOn(helper.getLevel(), helper.getBlockState(POS.east()),
				helper.absolutePos(POS.east()), player, 10);
		helper.assertValueEqual(player.getHealth(), health, "Gumdrop fall damage");
		helper.assertTrue(AdventSchedule.earned(player, "sugarcoated_fortress"), "Icing and bouncing should complete the advancement");
		helper.succeed();
	}

	@GameTest
	public void elfDeliveryAndProfessionTrade(GameTestHelper helper) {
		var player = player(helper);
		var elf = helper.spawnWithNoFreeWill(ModEntities.ELF, POS);
		elf.setTinker(false);
		hold(player, ModItems.GINGERBREAD_COOKIE, 8);
		player.interactOn(elf, HAND, Vec3.ZERO);
		helper.assertValueEqual(player.getItemInHand(HAND).getCount(), 4, "Delivery consumes four cookies");
		helper.assertValueEqual(player.getInventory().countItem(AdventContent.WORKSHOP_COIN), 4, "Delivery awards coins");
		player.interactOn(elf, HAND, Vec3.ZERO);
		helper.assertValueEqual(player.getItemInHand(HAND).getCount(), 4, "A second delivery must wait until dawn");
		hold(player, AdventContent.WORKSHOP_COIN, 2);
		player.interactOn(elf, HAND, Vec3.ZERO);
		helper.assertValueEqual(player.getInventory().countItem(AdventContent.WORKSHOP_COIN), 4, "The Baker charges two coins");
		helper.assertValueEqual(player.getInventory().countItem(AdventContent.WINTER_SPICE), 2, "Baker trade reward");
		helper.succeed();
	}

	@GameTest
	public void hungStockingWaitsForTheNextDay(GameTestHelper helper) {
		var player = player(helper);
		var level = helper.getLevel();
		helper.setBlock(POS.north(), Blocks.STONE);
		var state = AdventContent.STOCKING.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
		helper.setBlock(POS, state);
		BlockPos pos = helper.absolutePos(POS);
		AdventContent.STOCKING.setPlacedBy(level, pos, level.getBlockState(pos), player, new ItemStack(AdventContent.STOCKING));
		var stocking = helper.getBlockEntity(POS, PresentBlockEntity.class);
		stocking.tickAdventStorage(level);
		helper.assertTrue(stocking.isEmpty(), "Re-hanging a stocking must not refill it the same day");
		helper.succeed();
	}

	@GameTest
	public void stockingFillsAndOpens(GameTestHelper helper) {
		var player = player(helper);
		helper.setBlock(POS.north(), Blocks.STONE);
		helper.setBlock(POS, AdventContent.STOCKING.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
		var stocking = helper.getBlockEntity(POS, PresentBlockEntity.class);
		helper.succeedWhen(() -> {
			helper.assertFalse(stocking.isEmpty(), "Stocking should fill on a real block-entity tick");
			click(helper, player, POS, Direction.SOUTH);
			helper.assertTrue(player.containerMenu != player.inventoryMenu, "Stocking should open a menu");
			helper.assertTrue(AdventSchedule.earned(player, "signed_sealed_delivered"), "Opening a filled stocking should count");
			player.closeContainer();
			stocking.clearContent();
			stocking.tickAdventStorage(helper.getLevel());
			helper.assertTrue(stocking.isEmpty(), "The stocking fills only once per Minecraft day");
		});
	}

	@GameTest
	public void starlightCarrotImprovesTamedReindeerOnce(GameTestHelper helper) {
		var player = player(helper);
		var deer = helper.spawnWithNoFreeWill(ModEntities.REINDEER, POS);
		hold(player, Items.GOLDEN_CARROT, 1);
		player.interactOn(deer, HAND, Vec3.ZERO);
		helper.assertTrue(deer.getOwner() == player, "Golden carrot should tame the reindeer");
		double speed = deer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		double jump = deer.getAttributeBaseValue(Attributes.JUMP_STRENGTH);
		hold(player, AdventContent.STARLIGHT_CARROT, 2);
		player.interactOn(deer, HAND, Vec3.ZERO);
		helper.assertTrue(deer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) >= speed + .10, "Carrot should increase speed");
		helper.assertTrue(deer.getAttributeBaseValue(Attributes.JUMP_STRENGTH) >= jump + .24, "Carrot should increase jump height");
		speed = deer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		player.interactOn(deer, HAND, Vec3.ZERO);
		helper.assertValueEqual(deer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), speed, "Repeat feed must not add a permanent upgrade");
		helper.succeed();
	}

	@GameTest
	public void cryoArmorReducesFreezeDamageAndFrostSwordChills(GameTestHelper helper) {
		var level = helper.getLevel();
		var player = player(helper);
		var bare = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.north());
		var armored = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.east());
		armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AdventContent.CRYO_HELMET));
		armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AdventContent.CRYO_CHESTPLATE));
		armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AdventContent.CRYO_LEGGINGS));
		armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(AdventContent.CRYO_BOOTS));
		bare.hurtServer(level, level.damageSources().freeze(), 8);
		armored.hurtServer(level, level.damageSources().freeze(), 8);
		float bareDamage = bare.getMaxHealth() - bare.getHealth();
		float armoredDamage = armored.getMaxHealth() - armored.getHealth();
		helper.assertTrue(armoredDamage > 0 && armoredDamage <= bareDamage * .25f, "Full Cryo armor should reduce freezing damage by at least 75%");

		var target = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS);
		hold(player, ModItems.FROST_SWORD, 1);
		player.attack(target);
		helper.assertTrue(target.hasEffect(MobEffects.SLOWNESS) && target.hasEffect(MobEffects.FREEZING) && target.getTicksFrozen() > 0,
				"A Frost Sword melee hit should slow and chill its target");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void helperKitsActInTheWorld(GameTestHelper helper) {
		var player = player(helper);
		helper.setBlock(POS.east(), Blocks.CHEST);
		var crop = POS.north();
		helper.setBlock(crop.below(), Blocks.FARMLAND);
		var wheat = (CropBlock) Blocks.WHEAT;
		helper.setBlock(crop, wheat.getStateForAge(wheat.getMaxAge()));
		hold(player, AdventContent.GINGERBREAD_GOLEM_KIT, 1);
		click(helper, player, POS.below(), Direction.UP);
		helper.assertTrue(player.getItemInHand(HAND).isEmpty(), "Successful kit placement should consume the kit");
		helper.assertEntityPresent(AdventEntities.GINGERBREAD_GOLEM);
		var sentinel = POS.south(2);
		hold(player, AdventContent.NUTCRACKER_KIT, 1);
		click(helper, player, sentinel.below(), Direction.UP);
		helper.assertEntityPresent(AdventEntities.NUTCRACKER);
		var zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, sentinel.west(3));
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		helper.succeedWhen(() -> {
			helper.assertBlockProperty(crop, CropBlock.AGE, 0);
			helper.assertContainerContains(POS.east(), Items.WHEAT);
			helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "Sentinel should shoot a hostile mob");
		});
	}

	@GameTest
	public void wishListAndMiracleBell(GameTestHelper helper) {
		var player = player(helper);
		var santa = helper.spawnWithNoFreeWill(AdventEntities.SANTA, POS);
		var book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Wish List"),
				"AnotherPlayer", 0, List.of(), true));
		player.setItemInHand(HAND, book);
		player.interactOn(santa, HAND, Vec3.ZERO);
		helper.assertFalse(book.isEmpty(), "Santa should reject a book signed by another player");
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "Wrong author cannot open a draft");
		for (String invalid : List.of("33 diamonds", "20 diamonds\n13 diamonds", "32 diamonds\n11 iron ingots",
				"0 diamonds", "command_block", "minecraft:bedrock", "1 diamond[custom_data={}]", "999999 diamonds",
				"coal\napple\nbread\ncarrot\npotato\nkelp\nbamboo\ncactus\nstone", "zombie_spawn_egg",
				"xmasjolly26:elf_spawn_egg", "minecraft:barrier", "minecraft:spawner", "infested_stone", "potion of luck")) {
			book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Wish List"),
					player.getGameProfile().name(), 0, List.of(Filterable.passThrough(Component.literal(invalid))), true));
			player.interactOn(santa, HAND, Vec3.ZERO);
			helper.assertTrue(player.containerMenu == player.inventoryMenu && !book.isEmpty() && !WishMenu.claimed(player),
					"Reject the entire invalid wish " + invalid);
		}
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Wish List"),
				player.getGameProfile().name(), 0, List.of(Filterable.passThrough(Component.literal("31 diamonds\n10 iron ingots")),
				Filterable.passThrough(Component.literal("1x minecraft:diamond"))), true));
		player.interactOn(santa, HAND, Vec3.ZERO);
		var menu = (WishMenu) player.containerMenu;
		helper.assertValueEqual(menu.draft.remaining(), 0, "All pages share one budget");
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.CONFIRM), "Require review");
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.ADD), "Stay within budget");
		menu.clickMenuButton(player, WishMenu.REVIEW);
		helper.assertFalse(book.isEmpty(), "Review keeps the book");
		menu.clickMenuButton(player, WishMenu.CONFIRM);
		helper.assertTrue(book.isEmpty() && WishMenu.claimed(player), "Consume the signed list once on confirmation");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 32, "Combine repeated items");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 10, "Deliver the requested iron");
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.CONFIRM), "A closed menu cannot deliver again");
		player.setItemInHand(HAND, ItemStack.EMPTY);
		player.interactOn(helper.spawnWithNoFreeWill(AdventEntities.SANTA, POS.east()), HAND, Vec3.ZERO);
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "Another Santa cannot grant another wish");

		player.setHealth(8);
		AdventEvents.reputation(player, 20);
		hold(player, AdventContent.MIRACLE_BELL, 1);
		player.gameMode.useItem(player, helper.getLevel(), player.getItemInHand(HAND), HAND);
		helper.assertValueEqual(player.getHealth(), 18f, "Miracle Bell should heal its user");
		helper.assertValueEqual(AdventEvents.naughtiness(player), 0, "Miracle Bell should clear reputation");
		helper.assertTrue(player.getCooldowns().isOnCooldown(player.getItemInHand(HAND)), "Miracle Bell should have a cooldown");
		helper.succeed();
	}

	@GameTest
	public void winterSeedWishes(GameTestHelper helper) {
		var player = player(helper);
		var santa = helper.spawnWithNoFreeWill(AdventEntities.SANTA, POS);
		var book = new ItemStack(Items.WRITTEN_BOOK);
		var requests = "elytra\nmending\npotion of healing\naxolotl bucket\n4 jungle saplings\ntadpole bucket\nbee nest with bees\nfirework rocket 3";
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Wish List"),
				player.getGameProfile().name(), 0, List.of(Filterable.passThrough(Component.literal(requests))), true));
		player.setItemInHand(HAND, book);
		player.interactOn(santa, HAND, Vec3.ZERO);
		var menu = (WishMenu) player.containerMenu;
		helper.assertValueEqual(menu.draft.selected().size(), 8, "Eight gifts on one list");
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.ADD + menu.draft.find("cactus")), "A ninth gift cannot fit");
		menu.clickMenuButton(player, WishMenu.REVIEW);
		menu.clickMenuButton(player, WishMenu.CONFIRM);
		var inventory = player.getInventory();
		helper.assertValueEqual(inventory.countItem(Items.ELYTRA), 1, "Late-game gear");
		helper.assertValueEqual(inventory.countItem(Items.AXOLOTL_BUCKET), 1, "Biome-exclusive animal");
		helper.assertValueEqual(inventory.countItem(Items.JUNGLE_SAPLING), 4, "Enough saplings for a jungle tree");
		var mending = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
		helper.assertTrue(inventory.contains(stack -> stack.is(Items.ENCHANTED_BOOK)
				&& stack.get(DataComponents.STORED_ENCHANTMENTS).getLevel(mending) == 1), "Book contains Mending");
		helper.assertTrue(inventory.contains(stack -> stack.is(Items.POTION) && stack.get(DataComponents.POTION_CONTENTS).is(Potions.HEALING)),
				"Potion retains its contents");
		helper.assertTrue(inventory.contains(stack -> stack.is(Items.BEE_NEST) && stack.get(DataComponents.BEES).bees().size() == 3),
				"Three bees in the nest");
		helper.assertTrue(inventory.contains(stack -> stack.is(Items.FIREWORK_ROCKET) && stack.get(DataComponents.FIREWORKS).flightDuration() == 3),
				"Flight duration preserved");
		helper.succeed();
	}

	@GameTest
	public void wishMapsNeedDestinations(GameTestHelper helper) {
		var player = player(helper);
		player.interactOn(helper.spawnWithNoFreeWill(AdventEntities.SANTA, POS), HAND, Vec3.ZERO);
		var menu = (WishMenu) player.containerMenu;
		int mansion = menu.draft.find("woodland mansion map");
		menu.clickMenuButton(player, WishMenu.ADD + menu.draft.find("filled map"));
		menu.clickMenuButton(player, WishMenu.ADD + mansion);
		menu.clickMenuButton(player, WishMenu.REVIEW);
		menu.clickMenuButton(player, WishMenu.CONFIRM);
		if (menu.draft.noDestination()) {
			helper.assertValueEqual(menu.draft.missingIndex(), mansion, "Identify missing destination");
			helper.assertFalse(WishMenu.claimed(player), "No charge when terrain is missing");
			helper.assertValueEqual(player.getInventory().countItem(Items.FILLED_MAP), 0, "No partial delivery");
			menu.clickMenuButton(player, WishMenu.EDIT);
			menu.clickMenuButton(player, WishMenu.CLEAR + mansion);
			menu.clickMenuButton(player, WishMenu.REVIEW);
			menu.clickMenuButton(player, WishMenu.CONFIRM);
		} else {
			helper.assertTrue(player.getInventory().contains(stack -> stack.is(Items.WOODLAND_MANSION_MAP)
					&& stack.has(DataComponents.MAP_ID)), "Explorer map has a real target");
		}
		helper.assertTrue(player.getInventory().contains(stack -> stack.is(Items.FILLED_MAP)
				&& stack.has(DataComponents.MAP_ID)), "Santa creates a local map");
		helper.succeed();
	}

	@GameTest
	public void wishCatalogAndInventory(GameTestHelper helper) throws IOException {
		var draft = new WishCatalog.Draft(helper.getLevel());
		helper.assertTrue(draft.gifts.size() > 1500, "Survival catalog covers all biomes");
		var keys = new java.util.HashSet<String>();
		var report = new StringBuilder("Book entry,Item or variant ID,Stars per item,Maximum per wish,Stars at maximum\n");
		for (var gift : draft.gifts) {
			helper.assertValueEqual(draft.gifts.get(draft.find(gift.key())).key(), gift.key(), "Exact book entry");
			report.append(gift.name()).append(',').append(gift.key()).append(',').append(gift.price())
					.append(',').append(gift.limit()).append(',').append(gift.price() * gift.limit()).append('\n');
			helper.assertTrue(keys.add(gift.key()) && gift.price() > 0 && gift.limit() > 0
					&& gift.limit() <= gift.sample().getMaxStackSize() && !gift.sample().isEmpty()
					&& gift.limit() * gift.price() <= WishCatalog.BUDGET, "Valid distinct gift " + gift.key());
		}
		Files.writeString(Path.of("santa-wish-values.csv"), report);
		for (String name : List.of("elytra", "netherite chestplate", "axolotl bucket", "bamboo", "mangrove propagule",
				"sniffer egg", "jungle sapling", "enchanted book mending", "enchanted book fortune 3", "potion of healing",
				"xmasjolly26:miracle_bell", "music_disc_11", "netherite_upgrade_smithing_template", "dragon egg")) {
			helper.assertTrue(draft.find(name) >= 0, "Available wish " + name);
		}
		int diamond = draft.find("diamond"), emerald = draft.find("emerald");
		var player = player(helper);
		var santa = helper.spawnWithNoFreeWill(AdventEntities.SANTA, POS);
		var server = helper.getLevel().getServer();
		try {
			AdventSchedule.setOverride(server, 6);
			player.interactOn(santa, HAND, Vec3.ZERO);
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "No early wish");
		} finally {
			AdventSchedule.setOverride(server, AdventSchedule.LAST_DAY);
		}
		player.interactOn(santa, HAND, Vec3.ZERO);
		var menu = (WishMenu) player.containerMenu;
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.REVIEW), "No empty orders");
		helper.assertFalse(menu.clickMenuButton(player, -1), "No invalid button ids");
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.ADD + draft.gifts.size()), "Reject out-of-range indices");
		menu.clickMenuButton(player, WishMenu.MAX + diamond);
		helper.assertValueEqual(menu.draft.count(diamond), 32, "Maximum diamonds");
		player.closeContainer();
		helper.assertFalse(WishMenu.claimed(player), "Cancelling is free");
		player.interactOn(santa, HAND, Vec3.ZERO);
		menu = (WishMenu) player.containerMenu;
		menu.clickMenuButton(player, WishMenu.MAX + emerald);
		helper.assertValueEqual(menu.draft.count(emerald), 64, "Emerald cap applies even with stars left");
		menu.clickMenuButton(player, WishMenu.ADD + diamond);
		menu.clickMenuButton(player, WishMenu.REVIEW);
		helper.assertFalse(menu.clickMenuButton(player, WishMenu.CLEAR), "The reviewed order is frozen");
		for (int i = 1; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
		menu.clickMenuButton(player, WishMenu.CONFIRM);
		helper.assertTrue(menu.draft.full() && !WishMenu.claimed(player), "Insufficient room preserves the wish");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 0, "No partial delivery");
		player.getInventory().setItem(1, ItemStack.EMPTY);
		menu.clickMenuButton(player, WishMenu.EDIT);
		menu.clickMenuButton(player, WishMenu.REVIEW);
		menu.clickMenuButton(player, WishMenu.CONFIRM);
		helper.assertTrue(WishMenu.claimed(player), "Retry with room for both gifts");
		helper.assertValueEqual(player.getInventory().countItem(Items.EMERALD), 64, "Deliver the edited list");
		helper.succeed();
	}

	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper helper) {
		var player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(POS.south())), 0, 0);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}

	private static void hold(ServerPlayer player, Item item, int count) {
		player.setItemInHand(HAND, new ItemStack(item, count));
	}

	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos local, Direction face) {
		BlockPos pos = helper.absolutePos(local);
		var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(HAND), HAND, hit);
	}
}
