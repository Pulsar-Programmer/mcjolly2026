package net.christmasmc.christmas.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventDecor;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventStorage;
import net.christmasmc.christmas.advent.AdventWorld;
import net.christmasmc.christmas.advent.ToymakerMenu;
import net.christmasmc.christmas.advent.WishMenu;
import net.christmasmc.christmas.client.ToymakerScreen;
import net.christmasmc.christmas.client.WishScreen;
import net.christmasmc.christmas.client.GiftWrapperScreen;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.KrampusMove;
import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class AdventClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		try (var world = context.worldBuilder().setUseConsistentSettings(true).create()) {
			save = world.getWorldSave();
			var server = world.getServer();
			var connection = world.getConnection();
			server.runCommand("fill -8 180 -8 8 180 24 minecraft:snow_block");
			server.runCommand("tp @a 0.5 181 0.5 0 0");
			server.runCommand("christmas day 2");
			testTree(context, world);
			server.runCommand("setblock 0 182 3 xmasjolly26:toymakers_workbench");
			connection.waitForChunksRender();
			server.runCommand("item replace entity @a hotbar.1 with xmasjolly26:permafrost_ore");
			server.runCommand("item replace entity @a hotbar.2 with xmasjolly26:peppermint_shard");
			context.waitFor(client -> client.player.getInventory().countItem(AdventContent.PEPPERMINT_SHARD) == 1
					&& client.player.getInventory().countItem(AdventContent.PERMAFROST_ORE.asItem()) == 1
					&& !benchHasLockedTooltip(client.player));

			var input = context.getInput();
			input.lookAt(new BlockPos(0, 182, 3));
			input.pressKey(options -> options.keyUse);
			context.waitForScreen(ToymakerScreen.class);
			testWorkbenchCraft(context, world);
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.waitTick();
			context.takeScreenshot("toymaker");

			context.runOnClient(client -> client.player.closeContainer());
			context.waitFor(client -> client.gui.screen() == null);
			server.waitFor(s -> connection.getServerPlayer().containerMenu == connection.getServerPlayer().inventoryMenu);
			server.runCommand("christmas day 6");
			server.runCommand("setblock 0 182 3 xmasjolly26:gift_wrapper");
			server.runCommand("item replace entity @a hotbar.1 with minecraft:cookie 8");
			server.runCommand("item replace entity @a hotbar.2 with xmasjolly26:red_wrapping_paper 2");
			context.waitFor(client -> client.level.getBlockState(new BlockPos(0, 182, 3)).is(AdventContent.WRAPPER)
					&& client.player.getInventory().countItem(AdventContent.WRAPPING_PAPERS.red()) == 2);
			input.pressKey(options -> options.keyUse);
			context.waitForScreen(GiftWrapperScreen.class);
			clickSlot(context, 55, ContainerInput.QUICK_MOVE);
			context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().is(Items.COOKIE));
			context.waitTicks(3);
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.waitTicks(3);
			context.runOnClient(client -> {
				var screen = (GiftWrapperScreen) client.gui.screen();
				var field = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
				var click = new MouseButtonEvent(field.getX() + 7, field.getY() + 7, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
				screen.mouseClicked(click, false);
				screen.mouseReleased(click);
			});
			input.typeChars("Steve");
			context.takeScreenshot("gift-wrapper");
			context.clickScreenButton("gui.xmasjolly26.wrapper.wrap");
			context.waitFor(client -> {
				var gift = client.player.containerMenu.getSlot(1).getItem();
				return gift.is(ModBlocks.RED_PRESENT.asItem()) && "Steve".equals(gift.get(AdventStorage.RECIPIENT));
			});
			clickSlot(context, 1, ContainerInput.QUICK_MOVE);
			server.waitFor(s -> connection.getServerPlayer().getInventory().countItem(ModBlocks.RED_PRESENT.asItem()) == 1
					&& connection.getServerPlayer().getInventory().countItem(AdventContent.WRAPPING_PAPERS.red()) == 1);
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(client -> client.gui.screen() == null);
			testIcingPrediction(context, world);
			server.runCommand("setblock 0 182 3 minecraft:air");
			server.runCommand("gamemode survival @a");
			// Spawn the sleigh first to exercise the order that used to erase deer interpolation.
			server.runCommand("summon xmasjolly26:sleigh 0.5 181 3.5");
			server.runCommand("summon xmasjolly26:reindeer 2.5 181 2.5 {advent_red_nose:1b,NoAI:1b}");
			connection.waitForClientboundEntityUpdates(ModEntities.SLEIGH, ModEntities.REINDEER);

			server.runCommand("item replace entity @a hotbar.0 with minecraft:golden_carrot");
			context.waitFor(client -> client.player.getMainHandItem().is(Items.GOLDEN_CARROT));
			useOnEntity(context, ModEntities.REINDEER);
			context.waitFor(client -> client.player.getMainHandItem().isEmpty());
			server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:reindeer_harness");
			context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.REINDEER_HARNESS));
			useOnEntity(context, ModEntities.REINDEER);
			context.waitFor(client -> client.player.getMainHandItem().has(AdventStorage.HARNESS_TARGET));
			useOnEntity(context, ModEntities.SLEIGH);
			context.waitFor(client -> client.player.getMainHandItem().isEmpty());
			server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:stardust");
			context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.STARDUST));
			useOnEntity(context, ModEntities.SLEIGH);
			context.waitFor(client -> client.player.getMainHandItem().isEmpty());
			testGiftSack(context, world);
			useOnEntity(context, ModEntities.SLEIGH);
			context.waitFor(client -> client.player.getVehicle() instanceof SleighEntity);
			input.lookAt(0, 0);
			double startY = context.computeOnClient(client -> client.player.getVehicle().getY());
			input.holdKeyFor(options -> options.keyJump, 20);
			context.waitFor(client -> client.player.getVehicle().getY() > startY + 2);
			server.waitFor(s -> connection.getServerPlayer().getVehicle() instanceof SleighEntity sleigh && sleigh.getY() > startY + 2);
			context.runOnClient(client -> {
				var sleigh = (SleighEntity) client.player.getVehicle();
				var deer = client.level.getEntitiesOfClass(net.christmasmc.christmas.entity.ReindeerEntity.class,
						sleigh.getBoundingBox().inflate(4)).getFirst();
				Vec3 travel = sleigh.position().subtract(sleigh.oldPosition());
				Vec3 deerTravel = deer.position().subtract(deer.oldPosition());
				if (travel.horizontalDistance() < .01 || deerTravel.distanceTo(travel) > .001)
					throw new AssertionError("Straight flight must preserve both interpolation endpoints: " + travel + " vs " + deerTravel);
				if (!deer.walkAnimation.isMoving()) throw new AssertionError("Hitched deer should stride during flight");
			});
			double beforeDescent = context.computeOnClient(client -> client.player.getVehicle().getY());
			input.holdKeyFor(options -> options.keyDown, 15);
			context.waitFor(client -> client.player.getVehicle().getY() < beforeDescent - 1);
			input.holdKeyFor(options -> options.keyShift, 2);
			context.waitFor(client -> !client.player.isPassenger());

			testGrapple(context, world);
			testCannon(context, world);
			testSantaArrival(context, world);
			testKrampus(context, world);
			testSnowyChunk(context, world);
		}
		try (var reopened = save.open()) {
			check(reopened.getServer().computeOnServer(server -> AdventSchedule.day(server) == 6),
					"Reopening the world must retain the Advent override");
			check(reopened.getServer().computeOnServer(server -> WishMenu.claimed(reopened.getConnection().getServerPlayer())),
					"Reopening the world must retain the Christmas wish");
			reopened.getServer().runCommand("christmas day auto");
			int expected = AdventSchedule.dayForDateTime(java.time.LocalDateTime.now(java.time.ZoneId.of(
					System.getProperty("christmas.timezone", "America/New_York"))), Integer.getInteger("christmas.year", 2026));
			check(reopened.getServer().computeOnServer(server -> AdventSchedule.day(server) == expected),
					"Auto must restore the configured calendar");
		}
		testNaturalWorldgen(context);
	}

	private static void testNaturalWorldgen(ClientGameTestContext context) {
		// A fixed normal-world seed exercises biome selection and structure starts, which
		// the flat interaction fixture cannot cover.
		try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(state -> {
			state.setSeed("20261213");
			state.setAllowCommands(true);
			state.setGenerateStructures(true);
		}).create()) {
			var server = world.getServer();
			server.runCommand("christmas day 0");
			BlockPos workshop = server.computeOnServer(s -> {
				var level = s.overworld();
				var ice = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.ICE_SPIKES).value();
				var features = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
				for (String ore : java.util.List.of("peppermint_ore", "permafrost_ore")) {
					var key = ResourceKey.create(Registries.PLACED_FEATURE, ChristmasMod.id(ore));
					check(ice.getGenerationSettings().hasFeature(features.getOrThrow(key).value()), "Missing " + ore);
				}
				for (String id : java.util.List.of("holiday_village", "reindeer_rescue", "gingerbread_cabin",
						"sleigh_wreck", "frozen_lake_run", "krampus_hideout")) {
					var tag = TagKey.create(Registries.STRUCTURE, ChristmasMod.id(id));
					check(level.findNearestMapStructure(tag, BlockPos.ZERO, 32, false) != null, "Missing landmark " + id);
				}
				var player = world.getConnection().getServerPlayer();
				var compass = new ItemStack(AdventContent.NORTH_POLE_COMPASS);
				player.setItemInHand(InteractionHand.MAIN_HAND, compass);
				compass.use(level, player, InteractionHand.MAIN_HAND);
				return compass.get(DataComponents.LODESTONE_TRACKER).target().orElseThrow().pos();
			});
			server.runCommand("tp @a " + (workshop.getX() + .5) + " " + workshop.getY() + " " + (workshop.getZ() + .5));
			world.getConnection().waitForChunksRender();
			var area = new AABB(workshop).inflate(12);
			var giftPos = server.computeOnServer(s -> {
				var level = s.overworld();
				check(level.getBlockState(workshop.below()).is(Blocks.SPRUCE_PLANKS), "Compass should lead to the workshop floor");
				check(level.getEntities(ModEntities.ELF, area, e -> true).isEmpty(), "Outpost crew arrived early");
				check(hasOre(level, ChunkPos.containing(workshop), AdventContent.PEPPERMINT_ORE), "Missing day 0 ore");
				for (var pos : BlockPos.betweenClosed(workshop.offset(-6, 0, -6), workshop.offset(6, 0, 6))) {
					if (level.getBlockEntity(pos) instanceof PresentBlockEntity present && present.sealed()) return pos.immutable();
				}
				throw new AssertionError("Expected a sealed outpost reward on day 0");
			});
			server.runCommand("christmas day 6");
			server.waitFor(s -> s.overworld().getEntities(AdventEntities.NUTCRACKER, area, e -> true).size() == 1);
			server.runOnServer(s -> {
				var level = s.overworld();
				var elves = level.getEntities(ModEntities.ELF, area, e -> true);
				check(elves.size() == 2, "Expected both outpost elves, found " + elves);
				var gift = (PresentBlockEntity) level.getBlockEntity(giftPos);
				gift.prepareLoot(level);
				check(!gift.isEmpty(), "Expected loot in the same present on day 11");
			});
		}
	}

	private static void testTree(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		BlockPos pos = new BlockPos(0, 182, 3);
		server.runCommand("setblock 0 181 3 xmasjolly26:christmas_tree[north=4]");
		server.runCommand("setblock 0 182 3 xmasjolly26:christmas_tree[tier=1]");
		server.runCommand("setblock 0 183 3 xmasjolly26:christmas_tree[tier=2,north=1]");
		world.getConnection().waitForChunksRender();
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:red_ornament 4");
		context.waitFor(client -> client.player.getMainHandItem().is(ModBlocks.RED_ORNAMENT.asItem()));
		for (int i = 1; i <= 4; i++) {
			int expected = i;
			context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
			context.waitFor(client -> client.level.getBlockEntity(pos) instanceof ChristmasTreeBlockEntity tree
					&& tree.count(Direction.NORTH) == expected);
		}
		server.runCommand("tp @a 2.5 181 -1.5 22 2");
		context.waitTicks(12);
		context.takeScreenshot("christmas-tree");
		server.runCommand("tp @a 0.5 181 0.5 0 0");
		server.runCommand("fill 0 181 3 0 183 3 minecraft:air");
		server.runCommand("item replace entity @a hotbar.0 with minecraft:air");
	}

	private static void testIcingPrediction(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		BlockPos pos = new BlockPos(0, 182, 3);
		server.runCommand("setblock 0 182 3 xmasjolly26:gingerbread_trapdoor[open=false]");
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:piping_bag");
		context.waitFor(client -> client.level.getBlockState(pos).is(AdventContent.GINGERBREAD_TRAPDOOR)
				&& client.player.getMainHandItem().is(AdventContent.PIPING_BAG));
		context.runOnClient(client -> {
			var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
			check(!client.level.getBlockState(pos).getValue(TrapDoorBlock.OPEN),
					"Applying icing must not open the trapdoor while waiting for the server");
		});
		context.waitFor(client -> client.level.getBlockState(pos).getValue(AdventDecor.ICING) == 1
				&& !client.level.getBlockState(pos).getValue(TrapDoorBlock.OPEN));
	}

	private static void testWorkbenchCraft(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("christmas day 4");
		clickSlot(context, 38, ContainerInput.PICKUP);
		clickSlot(context, 1, ContainerInput.PICKUP);
		context.waitFor(client -> client.player.containerMenu.getSlot(1).getItem().is(AdventContent.PERMAFROST_ORE.asItem()));
		check(context.computeOnClient(client -> client.player.containerMenu.getSlot(0).getItem().isEmpty()),
				"An ore in the workbench must wait for the catalyst");
		clickSlot(context, 39, ContainerInput.QUICK_MOVE);
		context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().is(AdventContent.CRYO_INGOT));
		clickSlot(context, 0, ContainerInput.QUICK_MOVE);
		server.waitFor(s -> {
			var player = world.getConnection().getServerPlayer();
			return player.containerMenu instanceof ToymakerMenu bench && !bench.hasCatalyst()
					&& player.getInventory().countItem(AdventContent.CRYO_INGOT) == 1;
		});
	}

	private static void clickSlot(ClientGameTestContext context, int slot, ContainerInput action) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(
				client.player.containerMenu.containerId, slot, 0, action, client.player));
	}

	private static void testGiftSack(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		var connection = world.getConnection();
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:gift_sack");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.GIFT_SACK));
		useOnEntity(context, ModEntities.SLEIGH);
		context.waitFor(client -> client.player.getMainHandItem().isEmpty());

		server.runCommand("item replace entity @a hotbar.1 with minecraft:diamond 2");
		context.waitFor(client -> client.player.getInventory().countItem(Items.DIAMOND) == 2);
		var input = context.getInput();
		input.holdKey(options -> options.keyShift);
		server.waitFor(s -> connection.getServerPlayer().isShiftKeyDown());
		useOnEntity(context, ModEntities.SLEIGH);
		input.releaseKey(options -> options.keyShift);
		context.waitFor(client -> client.player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 3);
		clickSlot(context, 55, ContainerInput.QUICK_MOVE);
		server.waitFor(s -> connection.getServerPlayer().containerMenu.getSlot(0).getItem().is(Items.DIAMOND));
		input.pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(client -> client.gui.screen() == null);
	}

	private static void testGrapple(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("tp @a 6.5 181 0.5 0 0");
		server.runCommand("fill 6 181 17 6 184 17 minecraft:packed_ice");
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:chain_grapple");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.CHAIN_GRAPPLE));
		context.getInput().lookAt(0, 0);
		context.waitTicks(6);
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()));
		context.waitTicks(4);
		context.takeScreenshot("grapple");
		server.waitFor(s -> world.getConnection().getServerPlayer().getZ() > 3);
		context.waitFor(client -> !client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()));
		server.runCommand("fill 6 181 17 6 184 17 minecraft:air");

		server.runCommand("tp @a 6.5 181 0.5 0 4");
		server.runCommand("summon minecraft:cow 6.5 181 10.5 {NoAI:1b}");
		world.getConnection().waitForClientboundEntityUpdates(EntityTypes.COW);
		context.getInput().lookAt(0, 4);
		context.getInput().pressKey(options -> options.keyUse);
		server.waitFor(s -> {
			var player = world.getConnection().getServerPlayer();
			return !player.level().getEntities(EntityTypes.COW, player.getBoundingBox().inflate(12),
					cow -> cow.hasEffect(MobEffects.SLOWNESS)).isEmpty();
		});
		context.waitTicks(4);
		context.takeScreenshot("grapple_mob");
		context.waitTicks(14);

		// Verify holding right-click fires again once cooldown expires.
		context.waitFor(client -> !client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()));
		server.runCommand("tp @a 6.5 181 0.5 0 0");
		server.runCommand("fill 6 181 17 6 184 17 minecraft:packed_ice");
		context.getInput().lookAt(0, 0);
		context.waitTicks(2);
		context.getInput().holdKeyFor(options -> options.keyUse, 40);
		check(context.computeOnClient(client -> client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem())),
				"Holding right-click should re-fire grapple after cooldown");
		server.waitFor(s -> world.getConnection().getServerPlayer().getZ() > 3);
		context.waitFor(client -> !client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()));
		server.runCommand("fill 6 181 17 6 184 17 minecraft:air");
	}

	private static void testCannon(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		var connection = world.getConnection();
		server.runCommand("tp @a -5.5 181 0.5 0 12");
		server.runCommand("summon minecraft:pig -5.5 181 5.5 {NoAI:1b}");
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:snowball_cannon");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.SNOWBALL_CANNON));
		context.getInput().lookAt(0, 12);
		context.getInput().pressKey(options -> options.keyUse);
		connection.waitForServerboundPackets();
		check(server.computeOnServer(s -> {
			var player = connection.getServerPlayer();
			return !player.getCooldowns().isOnCooldown(player.getMainHandItem());
		}), "An empty cannon must refuse to shoot in survival");
		server.runCommand("item replace entity @a hotbar.1 with minecraft:blue_ice 2");
		context.waitFor(client -> client.player.getInventory().countItem(Items.BLUE_ICE) == 2);
		context.getInput().pressKey(options -> options.keyUse);
		server.waitFor(s -> connection.getServerPlayer().getInventory().countItem(Items.BLUE_ICE) == 1);
		server.waitFor(s -> {
			var player = connection.getServerPlayer();
			return player.level().getEntities(EntityTypes.PIG, player.getBoundingBox().inflate(8),
					pig -> pig.hasEffect(MobEffects.SLOWNESS) && pig.getHealth() < pig.getMaxHealth()).size() == 1;
		});
	}

	private static void testSantaArrival(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		var connection = world.getConnection();
		server.runCommand("difficulty peaceful");
		server.runCommand("time set midnight");
		server.runCommand("tp @a 0.5 181 13.5 0 0");
		server.runCommand("setblock 0 180 16 minecraft:stone");
		server.runCommand("setblock 2 181 16 xmasjolly26:chimney");
		server.runCommand("setblock -2 181 16 xmasjolly26:fireplace_brick");
		server.runCommand("setblock 1 181 17 minecraft:spruce_leaves[persistent=true]");
		server.runCommand("setblock 1 182 17 xmasjolly26:star_tree_topper");
		server.runCommand("setblock 0 181 17 xmasjolly26:red_ornament");
		server.runCommand("setblock -1 181 17 minecraft:stone");
		server.runCommand("setblock -1 181 16 xmasjolly26:fairy_lights[facing=north]");
		server.waitFor(s -> connection.getServerPlayer().hasEffect(AdventContent.COZY));
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:milk_and_cookies");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.MILK_AND_COOKIES.asItem()));
		BlockPos plate = new BlockPos(0, 181, 16);
		context.getInput().lookAt(0, 28);
		context.waitFor(client -> client.hitResult instanceof BlockHitResult hit
				&& hit.getBlockPos().equals(plate.below()) && hit.getDirection() == Direction.UP);
		context.getInput().pressKey(options -> options.keyUse);
		server.waitFor(s -> s.overworld().getBlockState(plate).is(AdventContent.MILK_AND_COOKIES));
		check(server.computeOnServer(s -> s.overworld().getEntities(AdventEntities.SANTA, santa -> true).isEmpty()),
				"Preparing the plate on day 12 must not bring Santa early");

		server.runCommand("christmas day 7");
		server.waitFor(s -> s.overworld().getBlockState(plate).isAir()
				&& !s.overworld().getEntities(AdventEntities.SANTA, santa -> true).isEmpty());
		server.runCommand("time set noon");
		server.runCommand("data merge entity @e[type=xmasjolly26:santa,limit=1] {NoAI:1b}");
		server.runCommand("tp @e[type=xmasjolly26:santa] 3.5 181 17.5 165 0");
		server.runCommand("tp @a 3.5 181 14.5 0 0");
		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:workshop_coin 16");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.WORKSHOP_COIN));
		useOnEntity(context, AdventEntities.SANTA);
		server.waitFor(s -> {
			var player = connection.getServerPlayer();
			return AdventSchedule.earned(player, "believe") && player.getInventory().contains(
					stack -> stack.is(AdventContent.GOLDEN_PRESENT.asItem()));
		});
		context.waitTicks(32);
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			client.gui.hud.getChat().clearMessages(false);
		});
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(2);
		context.takeScreenshot("santa");
		context.getInput().pressKey(InputConstants.KEY_F1);
		server.runCommand("item replace entity @a hotbar.0 with minecraft:air");
		context.waitFor(client -> client.player.getMainHandItem().isEmpty());
		useOnEntity(context, AdventEntities.SANTA);
		context.waitForScreen(WishScreen.class);
		clickWish(context, "Diamond");
		context.waitFor(client -> client.player.containerMenu instanceof WishMenu menu && menu.draft.remaining() == 485);
		clickWish(context, "Elytra");
		clickWish(context, "Jungle Sapling");
		context.waitFor(client -> client.player.containerMenu instanceof WishMenu menu && menu.draft.remaining() == 283);
		clickWish(context, ">");
		context.runOnClient(client -> {
			var screen = (WishScreen) client.gui.screen();
			var field = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
			var click = new MouseButtonEvent(field.getX() + 7, field.getY() + 7, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
			screen.mouseClicked(click, false);
			screen.mouseReleased(click);
		});
		context.getInput().typeChars("mending");
		clickWish(context, "Mending");
		context.waitFor(client -> client.player.containerMenu instanceof WishMenu menu && menu.draft.remaining() == 223);
		clickWish(context, "×");
		context.takeScreenshot("wish-list");
		clickWish(context, "Review wish");
		context.waitFor(client -> client.player.containerMenu instanceof WishMenu menu && menu.draft.reviewing());
		context.takeScreenshot("wish-review");
		clickWish(context, "Send to Santa");
		context.waitFor(client -> client.gui.screen() == null && client.player.getInventory().countItem(Items.DIAMOND) == 1
				&& client.player.getInventory().countItem(Items.ELYTRA) == 1
				&& client.player.getInventory().countItem(Items.ENCHANTED_BOOK) == 1);
	}

	private static void clickWish(ClientGameTestContext context, String label) {
		context.waitTick();
		context.runOnClient(client -> {
			var screen = (WishScreen) client.gui.screen();
			var button = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
					.filter(b -> b.isVisible() && b.active && b.getMessage().getString().equals(label)).findFirst().orElseThrow();
			var click = new MouseButtonEvent(button.getX() + 5, button.getY() + 5, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
			check(screen.mouseClicked(click, false), "Expected a click on " + label);
			screen.mouseReleased(click);
		});
	}

	private static void testKrampus(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("fill -16 220 -32 16 220 24 minecraft:snow_block");
		server.runCommand("tp @a 0.5 221 0.5 0 7");
		server.runCommand("difficulty normal");
		server.runCommand("effect give @a resistance 60 4 true");
		server.runCommand("item replace entity @a hotbar.0 with minecraft:air");
		world.getConnection().waitForChunksRender();
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			client.gui.hud.getChat().clearMessages(false);
		});
		server.runCommand("summon xmasjolly26:krampus 0.5 221 10.5");
		awaitMove(context, KrampusMove.CHAIN);
		server.runCommand("tp @a 3.5 221 0.5 18 3");
		context.waitTicks(5);
		context.takeScreenshot("krampus-chain");
		awaitMove(context, KrampusMove.STAGGER);
		awaitMove(context, KrampusMove.QUAKE);
		server.runCommand("tp @a 3.5 221 -7.5 0 6");
		context.waitTicks(19);
		context.takeScreenshot("krampus-wave");
		server.runCommand("kill @e[type=xmasjolly26:krampus]");
		server.runCommand("tp @a 0.5 221 0.5 0 3");
		server.runCommand("summon xmasjolly26:krampus_rex 0.5 221 9.5");
		awaitMove(context, KrampusMove.TOLL_OUT);
		context.takeScreenshot("krampus-rex");
		awaitMove(context, KrampusMove.TOLL_IN);
		server.runOnServer(s -> s.overworld().getEntities(AdventEntities.REX, rex -> true)
				.forEach(rex -> rex.setHealth(210)));
		awaitMove(context, KrampusMove.RITUAL);
		server.runCommand("tp @a 0.5 221 -6.5 0 3");
		context.waitTicks(4);
		context.takeScreenshot("krampus-ritual");
		server.runOnServer(s -> s.overworld().getEntities(AdventEntities.REX, rex -> true)
				.forEach(rex -> rex.setHealth(195)));
		awaitMove(context, KrampusMove.STAGGER);
		awaitMove(context, KrampusMove.CHARGE);
		var start = server.computeOnServer(s -> s.overworld().getEntities(AdventEntities.REX, rex -> true).getFirst().position());
		server.runCommand("tp @a 0.5 221 -16.5 0 6");
		context.waitTicks(4);
		context.takeScreenshot("krampus-rush");
		awaitMove(context, KrampusMove.RECOVER);
		check(server.computeOnServer(s -> s.overworld().getEntities(AdventEntities.REX, rex -> true).getFirst()
				.position().distanceToSqr(start) > 9 * 9), "Rex must travel down the marked lane");
		awaitMove(context, KrampusMove.COAL);
		server.runCommand("tp @a 0.5 221 -26.5 0 5");
		context.waitTicks(4);
		context.takeScreenshot("krampus-coal");
		server.runCommand("difficulty peaceful");
		server.runCommand("effect clear @a resistance");
	}

	private static void awaitMove(ClientGameTestContext context, KrampusMove move) {
		context.waitFor(client -> {
			for (var entity : client.level.entitiesForRendering()) {
				if (entity instanceof KrampusEntity boss && boss.isAlive() && boss.move() == move
						&& boss.moveAge() >= move.windup / 2) return true;
			}
			return false;
		});
	}

	private static void testSnowyChunk(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		var connection = world.getConnection();
		// Place the fixture before Advent in the flat test world.
		var chunk = new ChunkPos(26, 26);
		int x = chunk.getMinBlockX();
		int z = chunk.getMinBlockZ();
		var center = new BlockPos(chunk.getMiddleBlockX(), 56, chunk.getMiddleBlockZ());
		var water = center.offset(7, -1, 0);
		server.runCommand("christmas day 0");
		server.runCommand("tp @a " + (x + 1.5) + " 56 " + (z + 1.5));
		server.waitFor(s -> s.overworld().isLoaded(center));
		server.runCommand("fill " + x + " -24 " + z + " " + (x + 15) + " 55 " + (z + 15) + " minecraft:stone");
		server.runCommand("fillbiome " + x + " -24 " + z + " " + (x + 15) + " 64 " + (z + 15) + " minecraft:ice_spikes");
		server.runCommand("place template xmasjolly26:north_pole_outpost " + (x + 2) + " 55 " + (z + 2));
		server.waitFor(s -> s.overworld().getBlockState(center.offset(4, 0, -4)).is(Blocks.CHEST));
		server.runCommand("christmas day 4");
		context.waitTicks(25);
		check(!hasOre(world, chunk, AdventContent.PEPPERMINT_ORE) && !hasOre(world, chunk, AdventContent.PERMAFROST_ORE),
				"Unlocks must leave the stone in existing chunks alone");

		server.runCommand("time set 1000");
		server.runCommand("christmas day 5");
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(water, Blocks.WATER.defaultBlockState()));
		server.runCommand("tp @a " + (x + 13.5) + " 56 " + (z + 8.5));
		server.waitFor(s -> AdventWorld.blizzard(s.overworld(), water) && s.overworld().getBlockState(water).is(Blocks.ICE));
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(water, Blocks.STONE.defaultBlockState()));
		server.runCommand("time set noon");
		server.runCommand("christmas day 11");
		server.runCommand("tp @a " + (center.getX() + .5) + " 56 " + (center.getZ() + .5));
		server.waitFor(s -> AdventSchedule.earned(connection.getServerPlayer(), "secret_of_the_north"));

		server.runCommand("item replace entity @a hotbar.0 with xmasjolly26:north_pole_compass");
		context.waitFor(client -> client.player.getMainHandItem().is(AdventContent.NORTH_POLE_COMPASS));
		context.getInput().lookAt(0, -80);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> {
			var tracker = client.player.getMainHandItem().get(DataComponents.LODESTONE_TRACKER);
			return tracker != null && tracker.target().orElseThrow().pos().equals(center);
		});
	}

	private static boolean hasOre(TestSingleplayerContext world, ChunkPos chunk, Block ore) {
		return world.getServer().computeOnServer(s -> hasOre(s.overworld(), chunk, ore));
	}

	private static boolean hasOre(ServerLevel level, ChunkPos chunk, Block ore) {
		var loaded = level.getChunkSource().getChunkNow(chunk.x(), chunk.z());
		if (loaded == null) return false;
		var min = new BlockPos(chunk.getMinBlockX(), -24, chunk.getMinBlockZ());
		var max = new BlockPos(chunk.getMaxBlockX(), 55, chunk.getMaxBlockZ());
		for (var pos : BlockPos.betweenClosed(min, max)) {
			if (loaded.getBlockState(pos).is(ore)) return true;
		}
		return false;
	}

	private static void useOnEntity(ClientGameTestContext context, EntityType<?> type) {
		// Aim at the hitbox, including low hulls with block centers above them.
		float[] rotation = context.computeOnClient(client -> {
			for (var candidate : client.level.entitiesForRendering()) {
				if (candidate.getType() != type) continue;
				var delta = candidate.getBoundingBox().getCenter().subtract(client.player.getEyePosition());
				float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
				float pitch = (float) Math.toDegrees(Math.atan2(-delta.y, delta.horizontalDistance()));
				return new float[]{yaw, pitch};
			}
			throw new AssertionError("Client did not receive " + type);
		});
		context.getInput().lookAt(rotation[0], rotation[1]);
		context.waitFor(client -> client.hitResult instanceof EntityHitResult hit && hit.getEntity().getType() == type);
		context.getInput().pressKey(options -> options.keyUse);
	}

	private static boolean benchHasLockedTooltip(net.minecraft.world.entity.player.Player player) {
		return new ItemStack(AdventContent.WORKBENCH).getTooltipLines(Item.TooltipContext.EMPTY, player, TooltipFlag.NORMAL)
				.stream().anyMatch(line -> line.getString().contains("Unlocks Dec"));
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
