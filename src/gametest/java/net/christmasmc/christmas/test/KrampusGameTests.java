package net.christmasmc.christmas.test;

import static net.christmasmc.christmas.entity.KrampusMove.*;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.KrampusMove;
import net.christmasmc.christmas.registry.ModEntities;

public class KrampusGameTests {
	private static final BlockPos START = new BlockPos(1, 1, 1);

	/** Advance just the real server combat loop so we can position victims on precise frames. */
	private static class Boss extends KrampusEntity {
		private boolean visible = true;

		Boss(GameTestHelper helper, boolean rex) {
			super(rex ? AdventEntities.REX : ModEntities.KRAMPUS, helper.getLevel());
			helper.moveTo(this, START);
		}

		@Override public boolean hasLineOfSight(Entity target) { return visible; }

		void advance(int ticks) {
			for (int i = 0; i < ticks; i++) customServerAiStep((ServerLevel) level());
		}

		void await(GameTestHelper helper, KrampusMove expected) {
			for (int i = 0; i < 150 && move() != expected; i++) advance(1);
			helper.assertTrue(move() == expected, "Expected " + expected + " but got " + move());
		}
	}

	private static java.util.List<Mob> guardsNear(Boss boss, int radius) {
		return boss.level().getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(radius),
				mob -> mob.isAlive() && (mob.is(EntityTypes.FROSTBITE) || mob.is(EntityTypes.STRAY)));
	}

	@GameTest(structure = "xmasjolly26:krampus_rex_arena")
	public void krampusGuardsAvoidObstructionsAndRespectTheLimit(GameTestHelper helper) {
		BlockPos center = new BlockPos(20, 3, 20);
		Boss boss = new Boss(helper, false);
		helper.moveTo(boss, center);
		var target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, center.above(24));
		boss.setTarget(target);
		for (int y = 0; y < 3; y++) helper.setBlock(center.east(3).above(y), Blocks.STONE);
		boss.await(helper, COAL);
		boss.await(helper, SUMMON);
		boss.advance(SUMMON.windup);
		var guards = guardsNear(boss, 6);
		helper.assertTrue(guards.size() == 2 && guards.stream().allMatch(mob -> helper.getLevel().noCollision(mob)),
				"Krampus should find two open positions around the blocked mark");
		helper.assertTrue(guards.stream().anyMatch(mob -> mob.is(EntityTypes.STRAY) && mob.getMainHandItem().is(Items.BOW)),
				"Krampus should summon a Stray with its bow");
		for (var guard : guards) helper.moveTo(guard, center.north(8));
		boss.await(helper, COAL);
		boss.await(helper, SUMMON);
		boss.advance(SUMMON.windup);
		boss.await(helper, COAL);
		boss.advance(COAL.windup);
		boss.await(helper, COAL);
		helper.assertTrue(guardsNear(boss, 12).size() == 4, "Four living guards should prevent further summons");
		helper.succeed();
	}

	@GameTest(structure = "xmasjolly26:krampus_rex_arena")
	public void winterGuardSummonsFrostbitesAndAStray(GameTestHelper helper) {
		BlockPos center = new BlockPos(20, 3, 20);
		Boss boss = new Boss(helper, true);
		helper.moveTo(boss, center);
		var target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, center.above(24));
		boss.setTarget(target);
		boss.await(helper, HELLFIRE);
		boss.await(helper, COAL);
		boss.await(helper, SUMMON);
		boss.advance(SUMMON.windup - 1);
		helper.assertEntityNotPresent(EntityTypes.FROSTBITE);
		helper.assertEntityNotPresent(EntityTypes.STRAY);
		boss.advance(1);
		var guards = guardsNear(boss, 6);
		helper.assertTrue(guards.size() == 3 && guards.stream().allMatch(mob -> mob.getTarget() == target),
				"Rex should summon three guards focused on his opponent");
		helper.assertTrue(guards.stream().filter(mob -> mob.is(EntityTypes.FROSTBITE) && mob.getMainHandItem().is(Items.ICE_BALL)).count() == 1,
				"One Frostbite should throw Ice Balls");
		helper.assertTrue(guards.stream().filter(mob -> mob.is(EntityTypes.STRAY) && mob.getMainHandItem().is(Items.BOW)).count() == 1,
				"Rex should summon a Stray with its bow");
		helper.assertTrue(guards.stream().anyMatch(mob -> mob.is(EntityTypes.FROSTBITE) && mob.getMainHandItem().isEmpty()),
				"Rex should also summon a melee Frostbite");
		helper.succeed();
	}

	@GameTest
	public void krampusMeleeFreezesUntilCozy(GameTestHelper helper) {
		Boss boss = new Boss(helper, true);
		var cow = helper.spawnWithNoFreeWill(EntityTypes.COW, START.east());
		var level = helper.getLevel();
		cow.hurtServer(level, level.damageSources().mobAttack(boss), 1);
		helper.assertTrue(cow.hasEffect(MobEffects.FREEZING) && cow.getTicksFrozen() > 0,
				"Rex melee should start Freezing on impact");
		cow.addEffect(new MobEffectInstance(AdventContent.COZY, 100));
		helper.assertTrue(!cow.hasEffect(MobEffects.FREEZING) && cow.getTicksFrozen() == 0,
				"Cozy should thaw existing frost");
		cow.setInvulnerableTime(0);
		cow.hurtServer(level, level.damageSources().mobAttack(boss), 1);
		helper.assertFalse(cow.hasEffect(MobEffects.FREEZING), "Cozy should prevent another freeze");
		helper.succeed();
	}

	@GameTest
	public void krampusChainPullLimitsVerticalLaunch(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		helper.moveTo(boss, START.above(12));
		BlockPos midrange = START.offset(6, 6, 0);
		var creative = helper.makeMockPlayer(GameType.CREATIVE);
		helper.moveTo(creative, midrange);
		boss.setTarget(creative);
		boss.advance(161);
		helper.assertTrue(boss.move() == IDLE && !creative.hasEffect(MobEffects.SLOWNESS), "Leave creative players alone");

		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, midrange);
		boss.setTarget(pig);
		boss.await(helper, CHAIN);
		boss.advance(CHAIN.windup - 1);
		helper.assertTrue(!pig.hasEffect(MobEffects.SLOWNESS), "The chain must give a warning before pulling");
		boss.advance(1);
		helper.assertTrue(pig.hasEffect(MobEffects.SLOWNESS) && pig.hasEffect(MobEffects.FREEZING), "The chain should slow and freeze a target that stays in the mark");
		helper.assertTrue(pig.getDeltaMovement().y <= .45, "The chain should tug uphill without launching the target");
		helper.assertTrue(pig.getDeltaMovement().dot(boss.position().subtract(pig.position()).horizontal()) > 0,
				"The chain should pull toward Krampus");
		pig.removeEffect(MobEffects.SLOWNESS);
		boss.advance(RECOVER.windup);
		helper.assertTrue(boss.move() == IDLE && !pig.hasEffect(MobEffects.SLOWNESS), "Recovery must end without a second pull");
		helper.succeed();
	}

	@GameTest
	public void dodgingChainsStaggersKrampus(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(5));
		boss.setTarget(pig);
		boss.await(helper, CHAIN);
		helper.moveTo(pig, START.east(5).south(3));
		boss.advance(CHAIN.windup);
		helper.assertTrue(boss.move() == STAGGER && !pig.hasEffect(MobEffects.SLOWNESS) && !pig.hasEffect(MobEffects.FREEZING), "Dodge should break the chain");
		boss.advance(STAGGER.windup - 1);
		helper.assertTrue(boss.move() == STAGGER, "Preserve the opening for a counterattack");
		helper.succeed();
	}

	@GameTest
	public void furyWaveCanBeJumpedButEchoes(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(3));
		boss.setTarget(pig);
		boss.setHealth(boss.getMaxHealth() / 2);
		boss.await(helper, QUAKE);
		pig.setOnGround(false);
		boss.advance(QUAKE.windup + WAVE_TICKS);
		helper.assertTrue(boss.phase() == 1 && boss.move() == QUAKE && pig.getHealth() == pig.getMaxHealth(),
				"Airborne targets should clear the first wave");
		helper.assertFalse(pig.hasEffect(MobEffects.FREEZING), "Jumping should avoid Freezing");
		pig.setOnGround(true);
		boss.advance(QUAKE.windup + WAVE_TICKS);
		helper.assertTrue(boss.move() == RECOVER && pig.getHealth() < pig.getMaxHealth(), "The echo should catch grounded targets");
		helper.assertTrue(pig.hasEffect(MobEffects.FREEZING), "Hoarfrost should freeze grounded targets");
		helper.assertTrue(!pig.hasEffect(MobEffects.SLOWNESS), "A wave should not also apply the melee chill");
		helper.succeed();
	}

	@GameTest
	public void chargeCommitsAndStunsOnCollision(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(3));
		boss.setTarget(pig);
		boss.await(helper, CHARGE);
		helper.setBlock(START.east().below(), Blocks.STONE);
		var direction = boss.aim().subtract(boss.origin()).normalize();
		helper.moveTo(pig, START.south(3));
		boss.advance(CHARGE.windup);
		helper.assertTrue(boss.getDeltaMovement().dot(direction) > .8, "Rush must stay in the warned lane");
		boss.horizontalCollision = true;
		boss.advance(1);
		helper.assertTrue(boss.move() == STAGGER && boss.getDeltaMovement().horizontalDistance() == 0,
				"Running into a wall must stop and stagger the boss");
		helper.succeed();
	}

	@GameTest
	public void coalRainLocksMarksAndRespectsCover(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(3));
		helper.moveTo(boss, START.above(17));
		boss.setTarget(pig);
		boss.await(helper, COAL);
		helper.moveTo(pig, START.east(3).south(3));
		boss.advance(COAL.windup);
		helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "Moving clear of the locked marks must dodge the blast");
		boss.await(helper, COAL);
		boss.visible = false;
		boss.advance(COAL.windup);
		helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "Cover should block the blast");
		boss.visible = true;
		boss.await(helper, COAL);
		boss.advance(COAL.windup);
		helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "Staying in the mark must hurt");
		helper.succeed();
	}

	@GameTest
	public void rexReversesTheSafeRing(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(6));
		rex.setTarget(pig);
		rex.await(helper, TOLL_OUT);
		rex.advance(TOLL_OUT.windup);
		helper.assertTrue(pig.getHealth() == pig.getMaxHealth() && rex.move() == TOLL_IN, "The first toll leaves the outside safe");
		rex.advance(TOLL_IN.windup);
		helper.assertTrue(pig.getHealth() < pig.getMaxHealth() && rex.move() == RECOVER, "Staying outside should fail the second toll");
		helper.succeed();
	}

	@GameTest
	public void rexRitualCanBeBrokenOrCancelled(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(3));
		rex.setTarget(pig);
		rex.setHealth(210);
		rex.await(helper, RITUAL);
		rex.setHealth(198);
		rex.advance(1);
		helper.assertTrue(rex.phase() == 1 && rex.move() == STAGGER, "Twelve damage should interrupt the ritual");
		rex.advance(STAGGER.windup);
		rex.setHealth(110);
		rex.await(helper, RITUAL);
		rex.setTarget(null);
		rex.advance(RITUAL.windup);
		helper.assertTrue(rex.phase() == 2 && rex.move() == IDLE && pig.getHealth() == pig.getMaxHealth(),
				"Abandoning the encounter should cancel pending damage");
		helper.succeed();
	}

	@GameTest
	public void rexRitualHitsThePartyButSparesBystanders(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		var target = helper.spawnWithNoFreeWill(EntityTypes.COW, START.east(3));
		var bystander = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.south(2));
		var ally = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(ally, START.south(4));
		helper.getLevel().addFreshEntity(ally);
		rex.setHealth(200);
		rex.setTarget(target);
		rex.await(helper, RITUAL);
		rex.advance(RITUAL.windup - 1);
		helper.assertTrue(ally.getHealth() == ally.getMaxHealth(), "The party gets the full warning");
		rex.advance(1);
		helper.assertTrue(target.getHealth() < target.getMaxHealth(), "An uninterrupted ritual should hit the target");
		helper.assertTrue(ally.getHealth() < ally.getMaxHealth(), "The ritual should hit nearby survival players");
		ally.discard();
		helper.assertTrue(bystander.getHealth() == bystander.getMaxHealth(), "Do not hurt unrelated mobs");
		helper.succeed();
	}

	@GameTest
	public void midnightRetargetsSecondCoalVolley(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		helper.moveTo(rex, START.above(24));
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(3));
		rex.setHealth(100);
		rex.setTarget(pig);
		rex.await(helper, RITUAL);
		rex.advance(RITUAL.windup);
		helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "A target outside the arena is safe");
		rex.await(helper, COAL);
		helper.moveTo(pig, START.east(6).south(3));
		rex.advance(COAL.windup);
		helper.assertTrue(rex.move() == COAL && rex.aim().closerThan(pig.position(), .01)
				&& pig.getHealth() == pig.getMaxHealth(), "Dodging diagonally should lead to a newly aimed warning");
		rex.advance(COAL.windup);
		helper.assertTrue(rex.move() == RECOVER && pig.getHealth() < pig.getMaxHealth(), "Second volley must resolve and end");
		helper.succeed();
	}

	@GameTest
	public void phaseTwoCrownLeavesOnlyTheGoldBandSafe(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		var target = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.east(5));
		rex.setTarget(target);
		rex.setHealth(210);
		rex.await(helper, RITUAL);
		rex.setHealth(198);
		rex.await(helper, CROWN);
		var inner = helper.makeMockPlayer(GameType.SURVIVAL);
		var outer = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(inner, START.south(2));
		helper.moveTo(outer, START.south(9));
		helper.getLevel().addFreshEntity(inner);
		helper.getLevel().addFreshEntity(outer);
		rex.advance(CROWN.windup - 1);
		helper.assertTrue(inner.getHealth() == inner.getMaxHealth() && outer.getHealth() == outer.getMaxHealth(),
				"Both danger zones must wait for the full warning");
		rex.advance(1);
		helper.assertTrue(inner.getHealth() < inner.getMaxHealth() && outer.getHealth() < outer.getMaxHealth(),
				"Both sides of the gold band should take damage");
		inner.discard();
		outer.discard();
		helper.assertTrue(target.getHealth() == target.getMaxHealth(), "Five blocks out should be safe");
		helper.succeed();
	}

	@GameTest
	public void midnightHellfireTracksThreeSeparateMarks(GameTestHelper helper) {
		Boss rex = new Boss(helper, true);
		var target = helper.spawnWithNoFreeWill(EntityTypes.RAVAGER, START.east(24));
		rex.setTarget(target);
		rex.setHealth(100);
		rex.await(helper, RITUAL);
		rex.advance(RITUAL.windup);
		rex.await(helper, COAL);
		for (int i = 0; i < 2; i++) {
			helper.moveTo(target, START.east(27 + 3 * i).south(3 + 3 * i));
			rex.advance(COAL.windup);
		}
		rex.await(helper, HELLFIRE);
		for (int i = 0; i < 2; i++) {
			helper.moveTo(target, START.east(27 - 3 * i).south(3 - 3 * i));
			rex.advance(HELLFIRE.windup);
			helper.assertTrue(rex.move() == HELLFIRE && rex.aim().closerThan(target.position(), .01)
					&& target.getHealth() == target.getMaxHealth(), "Diagonal escape should trigger a fresh mark");
		}
		helper.moveTo(target, START.east(24).south(6));
		rex.advance(HELLFIRE.windup - 1);
		helper.assertTrue(target.getHealth() == target.getMaxHealth(), "The final strike needs a full warning");
		rex.advance(1);
		helper.assertTrue(rex.move() == RECOVER && target.getMaxHealth() - target.getHealth() >= 20,
				"Running along one arm of the cross should take a heavy hit and end the combo");
		helper.succeed();
	}
}
