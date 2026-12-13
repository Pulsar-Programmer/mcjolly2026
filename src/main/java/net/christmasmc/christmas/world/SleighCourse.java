package net.christmasmc.christmas.world;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModSounds;

public final class SleighCourse {
	private static final int GATE_COUNT = 5;
	private static final int MAX_TICKS = 20 * 100;
	private final List<BlockPos> gates;
	private final List<UUID> riders;
	private final long startTick;
	private int nextGate = 1;

	private SleighCourse(SleighEntity sleigh, List<BlockPos> gates, long startTick) {
		this.gates = gates;
		this.riders = sleigh.getPassengers().stream().map(Entity::getUUID).toList();
		this.startTick = startTick;
	}

	public static @Nullable SleighCourse start(ServerLevel level, SleighEntity sleigh) {
		BlockPos below = BlockPos.containing(sleigh.position().add(0.0, -0.1, 0.0));
		if (!level.getBlockState(below).is(Blocks.PACKED_ICE)) {
			return null;
		}
		Marker start = HolidayExploration.nearestMarker(level, sleigh.blockPosition(), 3, "gate_0");
		if (start == null || !insideGate(start.blockPosition(), sleigh.position())) {
			return null;
		}

		if (!AdventSchedule.unlocked(level, HolidayExploration.SLEIGH_DAY)) {
			if (sleigh.getControllingPassenger() instanceof ServerPlayer driver && sleigh.tickCount % 20 == 0) {
				driver.sendOverlayMessage(AdventSchedule.opensOn(HolidayExploration.SLEIGH_DAY));
			}
			return null;
		}

		List<BlockPos> gates = new ArrayList<>();
		gates.add(start.blockPosition());
		for (int i = 1; i < GATE_COUNT; i++) {
			Marker gate = HolidayExploration.nearestMarker(level, start.blockPosition(), 36, "gate_" + i);
			if (gate == null) {
				return null;
			}
			gates.add(gate.blockPosition());
		}
		SleighCourse course = new SleighCourse(sleigh, gates, level.getGameTime());
		course.announceGate(sleigh);
		return course;
	}

	public boolean tick(ServerLevel level, SleighEntity sleigh, ServerPlayer driver) {
		if (!this.riders.getFirst().equals(driver.getUUID()) || level.getGameTime() - this.startTick > MAX_TICKS
				|| !this.gates.getFirst().closerToCenterThan(sleigh.position(), 56)) {
			driver.sendOverlayMessage(HolidayExploration.name("course_reset"));
			return false;
		}
		if (!insideGate(this.gates.get(this.nextGate), sleigh.position())) {
			return true;
		}
		this.nextGate++;
		sleigh.playSound(ModSounds.JINGLE, 0.8f, 1.2f);
		if (this.nextGate < GATE_COUNT) {
			this.announceGate(sleigh);
			return true;
		}
		for (Entity rider : sleigh.getPassengers()) {
			if (rider instanceof ServerPlayer player && this.riders.contains(player.getUUID())) {
				ItemStack pennant = new ItemStack(Items.BANNER.red());
				pennant.set(DataComponents.CUSTOM_NAME, HolidayExploration.name("sleigh_pennant"));
				var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
				pennant.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder()
						.addIfRegistered(patterns, BannerPatterns.CROSS, DyeColor.WHITE)
						.addIfRegistered(patterns, BannerPatterns.BORDER, DyeColor.GREEN).build());
				HolidayExploration.give(player, pennant);
				player.sendSystemMessage(HolidayExploration.name("course_finished"));
				net.christmasmc.christmas.advent.AdventSchedule.progress(player, "thin_ice", "finish");
			}
		}
		return false;
	}

	private void announceGate(SleighEntity sleigh) {
		BlockPos delta = this.gates.get(this.nextGate).subtract(this.gates.get(this.nextGate - 1));
		Direction direction = Math.abs(delta.getX()) > Math.abs(delta.getZ())
				? (delta.getX() > 0 ? Direction.EAST : Direction.WEST)
				: (delta.getZ() > 0 ? Direction.SOUTH : Direction.NORTH);
		for (Entity rider : sleigh.getPassengers()) {
			if (rider instanceof ServerPlayer player) {
				boolean driverWithNavigator = rider == sleigh.getFirstPassenger() && sleigh.countPlayerPassengers() == 2;
				player.sendOverlayMessage(driverWithNavigator
						? HolidayExploration.name("course_driver_gate", this.nextGate + 1, GATE_COUNT)
						: HolidayExploration.name("course_gate", this.nextGate + 1, GATE_COUNT,
								HolidayExploration.name("direction_" + direction.getName())));
			}
		}
	}

	private static boolean insideGate(BlockPos gate, Vec3 position) {
		Vec3 delta = Vec3.atBottomCenterOf(gate).subtract(position);
		return Math.abs(delta.y) < 1.5 && delta.horizontalDistanceSqr() < 6.25;
	}
}
