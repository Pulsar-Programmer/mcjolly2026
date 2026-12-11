package net.christmasmc.christmas.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.registry.ModEntities;

public class KrampusGameTests {
	@GameTest
	public void krampusChainPullLimitsVerticalLaunch(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = new BlockPos(1, 1, 1);
		class TestKrampus extends KrampusEntity {
			TestKrampus(ServerLevel testLevel) {
				super(ModEntities.KRAMPUS, testLevel);
			}

			@Override
			public boolean hasLineOfSight(Entity target) {
				return true;
			}

			void tickCombat() {
				this.customServerAiStep(level);
			}
		}

		TestKrampus krampus = new TestKrampus(level);
		helper.moveTo(krampus, origin.above(12));
		BlockPos midrange = origin.offset(6, 6, 0);
		var creative = helper.makeMockPlayer(GameType.CREATIVE);
		helper.moveTo(creative, midrange);
		krampus.setTarget(creative);
		for (int tick = 0; tick <= 8 * 20; tick++) {
			krampus.tickCombat();
		}

		helper.assertTrue(!creative.hasEffect(MobEffects.SLOWNESS), "The chain should leave creative players alone");

		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, midrange);
		krampus.setTarget(pig);
		krampus.tickCombat();
		helper.assertTrue(pig.hasEffect(MobEffects.SLOWNESS), "The chain should slow a valid target immediately");
		helper.assertTrue(pig.getDeltaMovement().y <= 0.45, "The chain should tug targets uphill without launching them");
		helper.assertTrue(pig.getDeltaMovement().dot(krampus.position().subtract(pig.position()).multiply(1, 0, 1)) > 0,
				"The chain should pull the target toward Krampus");
		pig.removeEffect(MobEffects.SLOWNESS);
		krampus.tickCombat();
		helper.assertTrue(!pig.hasEffect(MobEffects.SLOWNESS), "The chain should have a cooldown after a successful pull");
		helper.succeed();
	}
}
