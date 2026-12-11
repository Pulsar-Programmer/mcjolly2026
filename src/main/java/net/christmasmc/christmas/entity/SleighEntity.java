package net.christmasmc.christmas.entity;

import java.util.function.Supplier;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.registry.ModSounds;

/** A two-seat runner sled with the boat's mounting, collision and vehicle synchronization. */
public class SleighEntity extends Boat {
	private Input driverInput = Input.EMPTY;
	private boolean jumpWasDown;
	private float turnRate;

	public SleighEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> dropItem) {
		super(type, level, dropItem);
	}

	public void setDriverInput(Input input) {
		this.driverInput = input;
	}

	@Override
	public void setInput(boolean left, boolean right, boolean forward, boolean backward) {
		// The local player also sends the standard rowing controls to all boats.
	}

	@Override
	public void tick() {
		boolean driving = this.isLocalInstanceAuthoritative() && this.getControllingPassenger() instanceof Player;
		if (driving) {
			this.drive(this.driverInput);
		} else {
			this.jumpWasDown = false;
			this.turnRate = 0;
		}
		this.driverInput = Input.EMPTY;
		super.tick();
	}

	private void drive(Input input) {
		boolean hop = input.jump() && !this.jumpWasDown;
		this.jumpWasDown = input.jump();
		Vec3 motion = this.getDeltaMovement();
		boolean afloat = this.isInWater();
		boolean grounded = this.onGround() && !afloat;
		int steering = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
		double speed = motion.horizontalDistance();

		Surface surface = afloat ? Surface.WATER : grounded ? this.surface() : Surface.GROUND;
		float turn = grounded || afloat ? 4.0f + 2.5f * (float) Math.min(speed / surface.topSpeed, 1) : 1.5f;
		this.turnRate = Mth.lerp(0.45f, this.turnRate, steering * turn);
		this.setYRot(this.getYRot() + this.turnRate);

		if (!grounded && !afloat) {
			// Boat physics applies 0.9 drag in the air. Keep most speed through a hop.
			this.setDeltaMovement(motion.multiply(0.98 / 0.9, 1, 0.98 / 0.9));
			return;
		}

		Vec3 forward = Vec3.directionFromRotation(0, this.getYRot());
		double along = motion.dot(forward);
		Vec3 sideways = new Vec3(motion.x, 0, motion.z).subtract(forward.scale(along));
		double vertical = motion.y;

		if (input.backward() && speed > 0.055 && along >= -0.035) {
			along *= 0.66;
			sideways = sideways.scale(0.66);
		} else if (input.backward() != input.forward()) {
			along += input.forward() ? surface.thrust : -0.032;
		}

		along = Math.clamp(along * surface.glide, -0.15, surface.topSpeed);
		Vec3 horizontal = forward.scale(along).add(sideways.scale(surface.sideGrip));
		double newSpeed = horizontal.horizontalDistance();
		if (newSpeed > surface.topSpeed) {
			horizontal = horizontal.scale(surface.topSpeed / newSpeed);
		} else if (newSpeed < 0.004) {
			horizontal = Vec3.ZERO;
		}

		if (hop && grounded) {
			vertical = 0.36;
			this.level().playLocalSound(this, ModSounds.SLEIGH_HOP, this.getSoundSource(), 0.45f, 1.15f);
		}
		if (surface == Surface.SNOW && newSpeed > 0.23 && this.level().isClientSide()) {
			this.spraySnow(forward, horizontal, sideways.horizontalDistance() > 0.10);
		}
		this.setDeltaMovement(horizontal.x, vertical, horizontal.z);
	}

	private Surface surface() {
		BlockState support = this.level().getBlockState(this.getOnPos());
		if (support.is(BlockTags.SNOW) || this.level().getBlockState(this.blockPosition()).is(BlockTags.SNOW)) {
			return Surface.SNOW;
		}
		return support.is(BlockTags.ICE) ? Surface.ICE : Surface.GROUND;
	}

	private void spraySnow(Vec3 forward, Vec3 motion, boolean sliding) {
		for (int side = -1; side <= 1; side += 2) {
			double x = this.getX() - 0.65 * forward.x + 0.42 * side * forward.z;
			double z = this.getZ() - 0.65 * forward.z - 0.42 * side * forward.x;
			double spray = sliding ? 0.17 : 0.07;
			this.level().addParticle(ParticleTypes.SNOWFLAKE, x, this.getY() + 0.06, z,
					-motion.x * 0.35 + spray * side * forward.z, 0.035, -motion.z * 0.35 - spray * side * forward.x);
		}
	}

	@Override
	public float getGroundFriction() {
		float friction = super.getGroundFriction();
		// Keep the boat's ground detection and use the runners' grip while occupied.
		if (friction > 0 && this.getControllingPassenger() instanceof Player) {
			return this.onGround() ? 1.0f : 0.9f;
		}
		return friction;
	}

	@Override
	public float maxUpStep() {
		return 0.5f;
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return 0.375;
	}

	@Override
	protected float getSinglePassengerXOffset() {
		return 0.2f;
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		if (passenger instanceof Player && this.isLocalInstanceAuthoritative()) {
			passenger.setYRot(passenger.getYRot() + this.turnRate);
			passenger.setYHeadRot(passenger.getYHeadRot() + this.turnRate);
		}
		super.positionRider(passenger, moveFunction);
	}

	private enum Surface {
		// Top speed, thrust, forward retention, lateral retention.
		SNOW(0.57, 0.049, 0.975, 0.83),
		ICE(0.73, 0.041, 0.987, 0.94),
		GROUND(0.25, 0.051, 0.85, 0.58),
		WATER(0.16, 0.036, 0.95, 0.55);

		private final double topSpeed;
		private final double thrust;
		private final double glide;
		private final double sideGrip;

		Surface(double topSpeed, double thrust, double glide, double sideGrip) {
			this.topSpeed = topSpeed;
			this.thrust = thrust;
			this.glide = glide;
			this.sideGrip = sideGrip;
		}
	}
}
