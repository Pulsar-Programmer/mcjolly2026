package net.christmasmc.christmas.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;

public class SleighGameTests {
	private static final Input GLIDE = new Input(true, false, false, false, false, false, false);
	private static final Input BRAKE = new Input(false, true, false, false, false, false, false);
	private static final Input TURN = new Input(true, false, false, true, false, false, false);
	private static final Input HOP = new Input(true, false, false, false, true, false, false);
	private static final BlockPos START = new BlockPos(3, 1, 2);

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
		setFloor(helper, floor);
		sleigh.setDeltaMovement(Vec3.ZERO);
		for (int i = 0; i < 30; i++) {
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
