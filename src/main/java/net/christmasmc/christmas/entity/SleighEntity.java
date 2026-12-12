package net.christmasmc.christmas.entity;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.world.SleighCourse;

/**
 * A two-seat sleigh. It uses boat controls and physics, but snow barely slows it down:
 * on snow it glides at roughly the speed of a boat on open water. On ice it behaves like
 * a boat on ice, and on other ground it drags like a boat on land.
 */
public class SleighEntity extends Boat {
	/** Extra speed kept each tick while on snow, on top of the snow's own friction. */
	private static final double SNOW_GLIDE = 1.45;
	private static final double MAX_SNOW_SPEED = 0.45;
	private @Nullable SleighCourse course;

	public SleighEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> dropItem) {
		super(type, level, dropItem);
	}

	@Override
	public void tick() {
		super.tick();

		if (this.level() instanceof ServerLevel level) {
			if (!(this.getControllingPassenger() instanceof ServerPlayer driver)) {
				this.course = null;
			} else if (this.course != null) {
				if (!this.course.tick(level, this, driver)) {
					this.course = null;
				}
			} else if (this.tickCount % 4 == 0) {
				this.course = SleighCourse.start(level, this);
			}
		}

		if (this.onGround() && this.isOnSnow()) {
			Vec3 motion = this.getDeltaMovement();
			double horizontal = motion.horizontalDistance();

			if (horizontal > 1.0E-4 && horizontal < MAX_SNOW_SPEED) {
				double boosted = Math.min(horizontal * SNOW_GLIDE, MAX_SNOW_SPEED);
				double scale = boosted / horizontal;
				this.setDeltaMovement(motion.x * scale, motion.y, motion.z * scale);
			}
		}
	}

	private boolean isOnSnow() {
		BlockPos pos = this.blockPosition();
		return isSnow(this.level().getBlockState(pos)) || isSnow(this.level().getBlockState(pos.below()));
	}

	private static boolean isSnow(BlockState state) {
		return state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(BlockTags.SNOW);
	}
}
