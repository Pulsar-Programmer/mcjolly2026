package net.christmasmc.christmas.test;

import static net.christmasmc.christmas.entity.KrampusMove.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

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
			this.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START)));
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

	@GameTest
	public void krampusChainPullLimitsVerticalLaunch(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		boss.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.above(12))));
		BlockPos midrange = START.offset(6, 6, 0);
		var creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.setPos(Vec3.atBottomCenterOf(helper.absolutePos(midrange)));
		boss.setTarget(creative);
		boss.advance(161);
		helper.assertTrue(boss.move() == IDLE && !creative.hasEffect(MobEffects.SLOWNESS), "Leave creative players alone");

		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, midrange);
		boss.setTarget(pig);
		boss.await(helper, CHAIN);
		boss.advance(CHAIN.windup - 1);
		helper.assertTrue(!pig.hasEffect(MobEffects.SLOWNESS), "The chain must give a warning before pulling");
		boss.advance(1);
		helper.assertTrue(pig.hasEffect(MobEffects.SLOWNESS), "The chain should slow a target that stays in the mark");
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
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(5));
		boss.setTarget(pig);
		boss.await(helper, CHAIN);
		pig.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.east(5).south(3))));
		boss.advance(CHAIN.windup);
		helper.assertTrue(boss.move() == STAGGER && !pig.hasEffect(MobEffects.SLOWNESS), "Dodge should break the chain");
		boss.advance(STAGGER.windup - 1);
		helper.assertTrue(boss.move() == STAGGER, "Preserve the opening for a counterattack");
		helper.succeed();
	}

	@GameTest
	public void furyWaveCanBeJumpedButEchoes(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(3));
		boss.setTarget(pig);
		boss.setHealth(boss.getMaxHealth() / 2);
		boss.await(helper, QUAKE);
		pig.setOnGround(false);
		boss.advance(QUAKE.windup + WAVE_TICKS);
		helper.assertTrue(boss.phase() == 1 && boss.move() == QUAKE && pig.getHealth() == pig.getMaxHealth(),
				"Airborne targets should clear the first wave");
		pig.setOnGround(true);
		boss.advance(QUAKE.windup + WAVE_TICKS);
		helper.assertTrue(boss.move() == RECOVER && pig.getHealth() < pig.getMaxHealth(), "The echo should catch grounded targets");
		helper.assertTrue(!pig.hasEffect(MobEffects.SLOWNESS), "A wave should not also apply the melee chill");
		helper.succeed();
	}

	@GameTest
	public void chargeCommitsAndStunsOnCollision(GameTestHelper helper) {
		Boss boss = new Boss(helper, false);
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(3));
		boss.setTarget(pig);
		boss.await(helper, CHARGE);
		helper.setBlock(START.east().below(), Blocks.STONE);
		var direction = boss.aim().subtract(boss.origin()).normalize();
		pig.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.south(3))));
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
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(3));
		boss.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.above(17))));
		boss.setTarget(pig);
		boss.await(helper, COAL);
		pig.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.east(3).south(3))));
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
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(6));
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
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(3));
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
		var target = helper.spawnWithNoFreeWill(EntityType.COW, START.east(3));
		var bystander = helper.spawnWithNoFreeWill(EntityType.PIG, START.south(2));
		var ally = helper.makeMockPlayer(GameType.SURVIVAL);
		ally.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.south(4))));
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
		rex.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.above(24))));
		var pig = helper.spawnWithNoFreeWill(EntityType.PIG, START.east(3));
		rex.setHealth(100);
		rex.setTarget(pig);
		rex.await(helper, RITUAL);
		rex.advance(RITUAL.windup);
		helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "A target outside the arena is safe");
		rex.await(helper, COAL);
		pig.setPos(Vec3.atBottomCenterOf(helper.absolutePos(START.east(6).south(3))));
		rex.advance(COAL.windup);
		helper.assertTrue(rex.move() == COAL && rex.aim().closerThan(pig.position(), .01)
				&& pig.getHealth() == pig.getMaxHealth(), "Dodging diagonally should lead to a newly aimed warning");
		rex.advance(COAL.windup);
		helper.assertTrue(rex.move() == RECOVER && pig.getHealth() < pig.getMaxHealth(), "Second volley must resolve and end");
		helper.succeed();
	}
}
