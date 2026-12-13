package net.christmasmc.christmas.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventWorld;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;

public class SleighGameTests {
	private static final Input GLIDE = new Input(true, false, false, false, false, false, false);
	private static final Input BRAKE = new Input(false, true, false, false, false, false, false);
	private static final Input TURN = new Input(true, false, false, true, false, false, false);
	private static final Input HOP = new Input(true, false, false, false, true, false, false);
	private static final BlockPos START = new BlockPos(3, 1, 2);

	@GameTest
	public void santaFliesWithARedNosedLeader(GameTestHelper helper) {
		var level = helper.getLevel();
		var start = helper.absolutePos(START).above(20);
		// The full team stretches about 10 blocks ahead, past the test's own chunks. A watching player would keep them loaded.
		for (int dx = -16; dx <= 32; dx += 16) level.getChunk(start.offset(dx, 0, 0));
		helper.assertTrue(AdventWorld.startFlyby(level, start), "Santa should start his flight");
		var area = new net.minecraft.world.phys.AABB(start).inflate(14);
		var sleigh = level.getEntitiesOfClass(SleighEntity.class, area).getFirst();
		var team = level.getEntitiesOfClass(ReindeerEntity.class, area);
		helper.assertTrue(team.size() == SleighEntity.MAX_TEAM && team.stream().allMatch(ReindeerEntity::isHitchedToSleigh),
				"All nine reindeer should be hitched, got " + team.size() + " of " + sleigh.teamSize());
		var names = team.stream().map(deer -> deer.getName().getString()).collect(java.util.stream.Collectors.toSet());
		helper.assertTrue(names.equals(java.util.Set.of("Rudolph", "Dasher", "Dancer", "Prancer", "Vixen", "Comet", "Cupid",
				"Donner", "Blitzen")), "Santa's team should be the reindeer from the stories, got " + names);
		var lead = team.stream().filter(ReindeerEntity::isRedNosed).findFirst().orElseThrow();
		helper.assertTrue(lead.getName().getString().equals("Rudolph"), "Rudolph should have the red nose");
		var dasher = team.stream().filter(deer -> deer.getName().getString().equals("Dasher")).findFirst().orElseThrow();
		var donner = team.stream().filter(deer -> deer.getName().getString().equals("Donner")).findFirst().orElseThrow();
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(sleigh.getX() > start.getX() + 1, "Santa's sleigh should fly forward");
			helper.assertTrue(team.stream().allMatch(deer -> deer == lead || lead.getX() > deer.getX() + 1),
					"Rudolph should lead the whole team");
			helper.assertTrue(dasher.getX() > donner.getX() + 4 && donner.getX() > sleigh.getX(),
					"Dasher should run in the front pair and Donner beside the sleigh");
			sleigh.ejectPassengers();
			sleigh.tick();
			helper.assertTrue(team.stream().allMatch(ReindeerEntity::isRemoved), "Santa’s team should leave after dismount");
			sleigh.discard();
			helper.succeed();
		});
	}

	@GameTest
	public void sleighHitchesAFullTeamOfNine(GameTestHelper helper) {
		setFloor(helper, Blocks.SNOW_BLOCK);
		SleighEntity sleigh = sleighWithDriver(helper);
		var owner = helper.makeMockServerPlayerInLevel();
		owner.setGameMode(GameType.SURVIVAL);
		var team = new java.util.ArrayList<ReindeerEntity>();
		for (int i = 0; i <= SleighEntity.MAX_TEAM; i++) {
			boolean red = i == 4;
			var deer = new ReindeerEntity(ModEntities.REINDEER, helper.getLevel()) {
				@Override public boolean isRedNosed() { return red; }
			};
			deer.setTamed(true);
			deer.setOwner(owner);
			deer.snapTo(sleigh.position().add(2, 0, 0), 0, 0);
			helper.getLevel().addFreshEntity(deer);
			owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.REINDEER_HARNESS));
			sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			drive(sleigh, Input.EMPTY);
			team.add(deer);
		}
		helper.assertValueEqual(sleigh.teamSize(), SleighEntity.MAX_TEAM, "A sleigh should take nine reindeer");
		helper.assertTrue(team.getLast().isHitchedToSleigh() == false, "A tenth reindeer should not fit");
		helper.assertTrue(owner.getMainHandItem().is(AdventContent.REINDEER_HARNESS), "The refused harness should stay in hand");
		var red = team.get(4);
		helper.assertTrue(team.subList(0, SleighEntity.MAX_TEAM).stream().allMatch(deer -> deer == red || red.getZ() > deer.getZ() + 1),
				"The red nose should lead all eight others");
		long pairs = team.subList(0, SleighEntity.MAX_TEAM).stream().filter(deer -> deer != red)
				.filter(deer -> Math.abs(deer.getX() - sleigh.getX()) > .5).count();
		helper.assertValueEqual(pairs, 8L, "The other eight should run side by side in pairs");

		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.SHEARS));
		owner.setShiftKeyDown(true);
		sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertValueEqual(sleigh.teamSize(), SleighEntity.MAX_TEAM - 1, "Shears should unhitch one reindeer");
		helper.assertTrue(!team.get(SleighEntity.MAX_TEAM - 1).isHitchedToSleigh(), "Shears unhitch the last reindeer hitched");
		helper.succeed();
	}

	@GameTest
	public void sleighGlidesDriftsAndBrakes(GameTestHelper helper) {
		SleighEntity sleigh = sleighWithDriver(helper);
		Vec3 start = sleigh.position();
		double groundSpeed = speedAfterGliding(helper, sleigh, start, Blocks.STONE);
		double snowSpeed = speedAfterGliding(helper, sleigh, start, Blocks.SNOW_BLOCK);
		double iceSpeed = speedAfterGliding(helper, sleigh, start, Blocks.PACKED_ICE);
		helper.assertTrue(snowSpeed > groundSpeed * 1.8, "Snow should let the sleigh build much more speed than stone");
		helper.assertTrue(iceSpeed > snowSpeed, "Ice should carry more speed than snow");

		float originalYaw = sleigh.getYRot();
		drive(sleigh, TURN);
		helper.assertTrue(sleigh.getYRot() > originalYaw, "Steering should turn the sleigh");
		helper.assertTrue(Math.abs(sleigh.getDeltaMovement().x) < 0.05, "The sleigh should carry its old heading into an icy turn");
		for (int i = 0; i < 10; i++) {
			sleigh.setPos(start);
			drive(sleigh, BRAKE);
		}
		helper.assertTrue(sleigh.getDeltaMovement().z < 0, "Holding back should brake before engaging reverse");
		helper.succeed();
	}

	@GameTest
	public void sleighOutrunsABoatOnIce(GameTestHelper helper) {
		SleighEntity sleigh = sleighWithDriver(helper);
		Vec3 start = sleigh.position();
		for (Block ice : new Block[]{Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE,
				Blocks.PACKED_ICE_BRICKS, Blocks.CHISELED_PACKED_ICE}) {
			double boat = SleighEntity.boatTopSpeedOn(ice.getFriction());
			double sleighSpeed = speedAfterGliding(helper, sleigh, start, ice, 200);
			helper.assertTrue(sleighSpeed > boat * 1.1,
					"A sleigh on " + ice + " should outrun a boat's " + boat + " blocks/tick, got " + sleighSpeed);
		}
		helper.succeed();
	}

	@GameTest
	public void sleighHopClearsOneBlock(GameTestHelper helper) {
		SleighEntity sleigh = sleighWithDriver(helper);
		setFloor(helper, Blocks.SNOW_BLOCK);
		helper.setBlock(START.south(3), Blocks.SNOW_BLOCK);
		drive(sleigh, Input.EMPTY);
		sleigh.setDeltaMovement(0, 0, 0.49);
		double initialY = sleigh.getY();
		double obstacleZ = helper.absolutePos(START.south(3)).getZ();
		boolean cleared = false;
		boolean landed = false;
		for (int i = 0; i < 22; i++) {
			drive(sleigh, HOP);
			cleared |= sleigh.getZ() >= obstacleZ + 1 && sleigh.getY() >= initialY + 1;
			landed |= sleigh.onGround();
			if (landed) {
				helper.assertTrue(sleigh.getDeltaMovement().y <= 0, "Holding jump should not cause another takeoff");
				// Stop feeding throttle near the boundary of the test structure.
				sleigh.setDeltaMovement(0, 0, 0);
			}
		}
		helper.assertTrue(cleared, "A moving sleigh should clear a one-block obstacle");
		helper.assertTrue(landed, "The hop should end with a landing");
		helper.succeed();
	}

	@GameTest
	public void sleighBumperPushesMonsterWhenMovedByClient(GameTestHelper helper) {
		AdventSchedule.setOverride(helper.getLevel().getServer(), AdventSchedule.LAST_DAY);
		setFloor(helper, Blocks.PACKED_ICE);
		SleighEntity sleigh = new SleighEntity(ModEntities.SLEIGH, helper.getLevel(), () -> ModItems.SLEIGH);
		Vec3 start = helper.absoluteVec(Vec3.atBottomCenterOf(START));
		sleigh.snapTo(start, 0, 0);
		helper.getLevel().addFreshEntity(sleigh);

		var driver = helper.makeMockServerPlayerInLevel();
		driver.setGameMode(GameType.SURVIVAL);
		driver.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.JINGLE_BELL_BUMPER));
		sleigh.interact(driver, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(sleigh.showsBumper(), "Installing the bumper should enable it on the sleigh");
		helper.assertTrue(driver.startRiding(sleigh), "The driver should mount the sleigh");

		Monster husk = ModEntities.KRAMPUS.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(husk != null, "Monster should spawn");
		husk.setNoAi(true);
		Vec3 huskStart = start.add(0, 0, 1.5);
		husk.snapTo(huskStart, 0, 0);
		helper.getLevel().addFreshEntity(husk);

		// Simulate client-authoritative vehicle movement where server deltaMovement stays zero.
		sleigh.tick();
		for (int i = 1; i <= 3; i++) {
			sleigh.setPos(start.add(0, 0, 0.5 * i));
			sleigh.tick();
		}
		helper.assertTrue(husk.getDeltaMovement().horizontalDistance() > 0.2 || husk.position().distanceTo(huskStart) > 0.1,
				"Jingle Bell Bumper should push monsters even when moved via client position updates");
		helper.succeed();
	}

	@GameTest
	public void sleighReindeerHitchAndDestroyPreservesUpgrades(GameTestHelper helper) {
		AdventSchedule.setOverride(helper.getLevel().getServer(), AdventSchedule.LAST_DAY);
		setFloor(helper, Blocks.SNOW_BLOCK);
		SleighEntity sleigh = new SleighEntity(ModEntities.SLEIGH, helper.getLevel(), () -> ModItems.SLEIGH);
		Vec3 start = helper.absoluteVec(Vec3.atBottomCenterOf(START));
		sleigh.snapTo(start, 0, 0);
		helper.getLevel().addFreshEntity(sleigh);

		var player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ReindeerEntity deer = ModEntities.REINDEER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(deer != null, "Reindeer should spawn");
		deer.setTamed(true);
		deer.setOwner(player);
		deer.snapTo(start.add(1, 0, 0), 0, 0);
		helper.getLevel().addFreshEntity(deer);

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.REINDEER_HARNESS));
		sleigh.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		sleigh.tick();
		helper.assertTrue(deer.isHitchedToSleigh(), "Hitched reindeer should sync its hitched state");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.JINGLE_BELL_BUMPER));
		sleigh.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(sleigh.showsBumper(), "Bumper should be installed before breaking");

		sleigh.destroy(helper.getLevel(), ModItems.SLEIGH);
		helper.assertTrue(!deer.isHitchedToSleigh(), "Destroying the sleigh should unhitch the reindeer");

		var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, sleigh.getBoundingBox().inflate(3));
		ItemStack droppedSleigh = drops.stream().map(ItemEntity::getItem)
				.filter(stack -> stack.is(ModItems.SLEIGH)).findFirst().orElse(ItemStack.EMPTY);
		helper.assertTrue(!droppedSleigh.isEmpty(), "Destroying the sleigh should drop the sleigh item");
		helper.assertTrue(droppedSleigh.has(DataComponents.ENTITY_DATA),
				"Dropped sleigh item should preserve upgrades in ENTITY_DATA");
		boolean droppedHarness = drops.stream().map(ItemEntity::getItem)
				.anyMatch(stack -> stack.is(AdventContent.REINDEER_HARNESS));
		helper.assertTrue(droppedHarness, "Destroying a hitched sleigh should drop the reindeer harness");
		helper.succeed();
	}

	@GameTest
	public void redNoseLeadsWhenHitchedFirst(GameTestHelper helper) {
		checkLeadAndFlight(helper, true);
	}

	@GameTest
	public void redNoseLeadsWhenHitchedSecond(GameTestHelper helper) {
		checkLeadAndFlight(helper, false);
	}

	private static void checkLeadAndFlight(GameTestHelper helper, boolean redFirst) {
		setFloor(helper, Blocks.SNOW_BLOCK);
		SleighEntity sleigh = sleighWithDriver(helper);
		var owner = helper.makeMockServerPlayerInLevel();
		owner.setGameMode(GameType.SURVIVAL);
		var red = new ReindeerEntity(ModEntities.REINDEER, helper.getLevel()) {
			@Override public boolean isRedNosed() { return true; }
		};
		var plain = new ReindeerEntity(ModEntities.REINDEER, helper.getLevel());
		for (var deer : redFirst ? java.util.List.of(red, plain) : java.util.List.of(plain, red)) {
			deer.setTamed(true);
			deer.setOwner(owner);
			deer.snapTo(sleigh.position().add(2, 0, 0), 0, 0);
			helper.getLevel().addFreshEntity(deer);
			owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.REINDEER_HARNESS));
			sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			drive(sleigh, Input.EMPTY);
			helper.assertTrue(deer.isHitchedToSleigh(), "Both reindeer should hitch");
		}
		helper.assertTrue(plain.getZ() > sleigh.getZ() && red.getZ() > plain.getZ() + 1,
				"The red nose should lead the team in front of the sleigh");
		helper.assertTrue(!sleigh.isNoGravity(), "Hitching alone should not unlock flight");
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.STARDUST));
		sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
		drive(sleigh, Input.EMPTY);
		double startY = sleigh.getY();
		for (int i = 0; i < 14; i++) drive(sleigh, HOP);
		helper.assertTrue(sleigh.getY() > startY + 2, "Stardust should enable sustained climbing");
		helper.succeed();
	}

	@GameTest
	public void starlightTeamBoostsLandAndFlight(GameTestHelper helper) {
		setFloor(helper, Blocks.SNOW_BLOCK);
		var sleigh = sleighWithDriver(helper);
		var owner = helper.makeMockServerPlayerInLevel();
		owner.setGameMode(GameType.SURVIVAL);
		Vec3 start = sleigh.position();
		var team = new ReindeerEntity[2];
		for (int i = 0; i < team.length; i++) {
			var deer = new ReindeerEntity(ModEntities.REINDEER, helper.getLevel()) {
				@Override public boolean isRedNosed() { return true; }
			};
			team[i] = deer;
			deer.setTamed(true);
			deer.setOwner(owner);
			deer.snapTo(start.add(2, 0, 0), 0, 0);
			helper.getLevel().addFreshEntity(deer);
			owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.REINDEER_HARNESS));
			sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			drive(sleigh, Input.EMPTY);
		}
		double base = speedAfterGliding(helper, sleigh, start, Blocks.SNOW_BLOCK);
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.STARLIGHT_CARROT, 2));
		team[0].mobInteract(owner, InteractionHand.MAIN_HAND);
		drive(sleigh, Input.EMPTY);
		double faster = speedAfterGliding(helper, sleigh, start, Blocks.SNOW_BLOCK);
		helper.assertTrue(Math.abs(faster / base - 1.25) < .01, "One upgraded deer should give 25% more speed");

		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.STARDUST));
		sleigh.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
		drive(sleigh, Input.EMPTY);
		// Compare both impulses in midair, away from the runners' ground friction.
		sleigh.setPos(start.add(0, 3, 0));
		drive(sleigh, HOP);
		sleigh.setDeltaMovement(Vec3.ZERO);
		drive(sleigh, HOP);
		double flight = sleigh.getDeltaMovement().horizontalDistance();
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdventContent.STARLIGHT_CARROT));
		team[1].mobInteract(owner, InteractionHand.MAIN_HAND);
		drive(sleigh, Input.EMPTY);
		sleigh.setDeltaMovement(Vec3.ZERO);
		drive(sleigh, HOP);
		double boostedFlight = sleigh.getDeltaMovement().horizontalDistance();
		helper.assertTrue(flight > 0 && Math.abs(boostedFlight / flight - 1.5 / 1.25) < .01,
				"Two upgraded deer should give 50% total forward flight boost, got " + flight + " then " + boostedFlight);
		helper.succeed();
	}

	private static SleighEntity sleighWithDriver(GameTestHelper helper) {
		SleighEntity sleigh = new SleighEntity(ModEntities.SLEIGH, helper.getLevel(), () -> ModItems.SLEIGH) {
			@Override
			public boolean isClientAuthoritative() {
				return false; // Run the driving simulation here in place of the mock player's client.
			}
		};
		sleigh.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(START)), 0, 0);
		helper.getLevel().addFreshEntity(sleigh);
		helper.assertTrue(helper.makeMockPlayer(GameType.SURVIVAL).startRiding(sleigh), "The driver should mount the sleigh");
		return sleigh;
	}

	private static double speedAfterGliding(GameTestHelper helper, SleighEntity sleigh, Vec3 start, Block floor) {
		return speedAfterGliding(helper, sleigh, start, floor, 30);
	}

	private static double speedAfterGliding(GameTestHelper helper, SleighEntity sleigh, Vec3 start, Block floor, int ticks) {
		setFloor(helper, floor);
		sleigh.setDeltaMovement(Vec3.ZERO);
		for (int i = 0; i < ticks; i++) {
			sleigh.setPos(start);
			drive(sleigh, GLIDE);
		}
		return sleigh.getDeltaMovement().horizontalDistance();
	}

	private static void setFloor(GameTestHelper helper, Block floor) {
		for (int x = 2; x <= 4; x++) {
			for (int z = 0; z <= 6; z++) {
				helper.setBlock(x, 0, z, floor);
			}
		}
	}

	private static void drive(SleighEntity sleigh, Input input) {
		sleigh.setDriverInput(input);
		sleigh.setOldPosAndRot();
		sleigh.tick();
	}
}
