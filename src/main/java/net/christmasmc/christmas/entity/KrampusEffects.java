package net.christmasmc.christmas.entity;

import static net.christmasmc.christmas.entity.KrampusMove.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Draw the warning geometry locally from the same locked points used for damage. */
final class KrampusEffects {
	private static final DustParticleOptions EMBER = new DustParticleOptions(0xff4422, 1.35f);
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xffcd46, 1.25f);
	private static final DustParticleOptions FROST = new DustParticleOptions(0x62edff, 1.25f);

	private KrampusEffects() {}

	static void tick(KrampusEntity boss) {
		Level level = boss.level();
		if (boss.phase() > 0 && boss.tickCount % 2 == 0) {
			double angle = boss.tickCount * .23;
			level.addParticle(boss.isRex() ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
					boss.getX() + .8 * Math.cos(angle), boss.getY() + .3, boss.getZ() + .8 * Math.sin(angle), 0, .05, 0);
		}
		KrampusMove move = boss.move();
		if (move == IDLE || move == RECOVER) return;
		int age = boss.moveAge();
		double progress = Math.min(1, (double) age / move.windup);
		Vec3 origin = boss.origin();
		Vec3 aim = boss.aim();
		switch (move) {
			case SUMMON -> {
				if (age % 3 != 0) return;
				for (Vec3 mark : summonMarks(origin)) {
					ring(level, mark, 1.25 - progress * .8, FROST, 12);
					level.addParticle(ParticleTypes.SNOWFLAKE, mark.x, mark.y + progress * 2, mark.z, 0, .04, 0);
				}
			}
			case HELLFIRE -> {
				if (age % 3 != 0) return;
				for (int i = -CROSS_LENGTH; i <= CROSS_LENGTH; i++) {
					for (int side = -1; side <= 1; side += 2) {
						ground(level, aim.add(i, 0, side * CROSS_WIDTH), EMBER);
						ground(level, aim.add(side * CROSS_WIDTH, 0, i), EMBER);
					}
					if (Math.abs(i) >= CROSS_LENGTH * (1 - progress)) {
						ground(level, aim.add(i, 0, 0), ParticleTypes.FLAME);
						ground(level, aim.add(0, 0, i), ParticleTypes.FLAME);
					}
				}
			}
			case CROWN -> {
				if (age % 3 != 0) return;
				ring(level, origin, CROWN_INNER, GOLD, 32);
				ring(level, origin, CROWN_OUTER, GOLD, 48);
				ring(level, origin, CROWN_INNER * progress, EMBER, 24);
				ring(level, origin, ARENA_RADIUS - (ARENA_RADIUS - CROWN_OUTER) * progress, EMBER, 56);
			}
			case CHAIN -> {
				if (age % 3 == 0) ring(level, aim, CHAIN_RADIUS, GOLD, 18);
				Vec3 glint = origin.add(0, 1.8, 0).lerp(aim.add(0, 1, 0), progress);
				level.addParticle(ParticleTypes.END_ROD, glint.x, glint.y, glint.z, 0, 0, 0);
			}
			case CHARGE -> {
				if (age >= move.windup) {
					level.addParticle(ParticleTypes.CLOUD, boss.getX(), boss.getY() + .2, boss.getZ(), 0, .03, 0);
				} else if (age % 3 == 0) {
					Vec3 step = aim.subtract(origin).horizontal().normalize().scale(RUSH_SPEED);
					Vec3 edge = step.rotateClockwise90().normalize().scale(RUSH_RADIUS);
					for (int i = 1; i <= RUSH_TICKS; i++) {
						Vec3 p = origin.add(step.scale(i));
						ground(level, p.add(edge), EMBER);
						ground(level, p.subtract(edge), EMBER);
						if (i <= progress * RUSH_TICKS) ground(level, p, GOLD);
					}
				}
			}
			case QUAKE -> {
				if (age < move.windup) {
					if (age % 2 == 0) ring(level, origin, 1 + 3 * (1 - progress), FROST, 20);
				} else {
					double radius = waveRadius(Math.min(WAVE_TICKS, age - move.windup));
					ring(level, origin, radius, ParticleTypes.SNOWFLAKE, 12 + (int) (radius * 4));
					ring(level, origin, radius, FROST, 16);
				}
			}
			case COAL -> {
				for (Vec3 mark : coalMarks(aim, boss.isRex() || boss.phase() > 0)) {
					if (age % 4 == 0) ring(level, mark, COAL_RADIUS, EMBER, 18);
					level.addParticle(ParticleTypes.FLAME, mark.x, mark.y + coalHeight(progress), mark.z, 0, .015, 0);
				}
			}
			case TOLL_OUT, TOLL_IN, RITUAL -> {
				if (age % 3 != 0) return;
				// The moving ring closes on the stationary boundary at the instant of the toll.
				double radius = switch (move) {
					case TOLL_OUT -> BELL_RADIUS * progress;
					case TOLL_IN -> ARENA_RADIUS - (ARENA_RADIUS - BELL_RADIUS) * progress;
					default -> ARENA_RADIUS * (1 - progress);
				};
				ring(level, origin, move == RITUAL ? ARENA_RADIUS : BELL_RADIUS, GOLD, 52);
				ring(level, origin, radius, EMBER, 44);
			}
			case STAGGER -> {
				double angle = age * .45;
				level.addParticle(ParticleTypes.CRIT, boss.getX() + Math.cos(angle) * .55,
						boss.getY() + boss.getBbHeight(), boss.getZ() + Math.sin(angle) * .55, 0, .02, 0);
			}
		}
	}

	private static void ring(Level level, Vec3 center, double radius, ParticleOptions particle, int count) {
		for (int i = 0; i < count; i++) {
			double angle = i * Math.TAU / count;
			ground(level, center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), particle);
		}
	}

	// Follow snow layers and steps without snapping up to tree canopies or roofs.
	private static void ground(Level level, Vec3 point, ParticleOptions particle) {
		BlockPos pos = BlockPos.containing(point).above();
		double y = point.y;
		for (int i = 0; i < 4; i++, pos = pos.below()) {
			double floor = level.getBlockFloorHeight(pos);
			if (Double.isFinite(floor)) {
				y = pos.getY() + floor;
				break;
			}
		}
		level.addParticle(particle, point.x, y + .16, point.z, 0, .01, 0);
	}
}
