package net.christmasmc.christmas.entity;

import java.util.List;
import java.util.Locale;

import net.minecraft.world.phys.Vec3;

/** Timings and footprints shared by server hit tests, model poses and client warnings. */
public enum KrampusMove {
	IDLE(0), CHAIN(22), CHARGE(26), QUAKE(24), COAL(30),
	TOLL_OUT(30), TOLL_IN(30), RITUAL(60), STAGGER(36), RECOVER(14),
	HELLFIRE(22), CROWN(34), SUMMON(36);

	public static final int CROSS_LENGTH = 8;
	public static final double CROSS_WIDTH = 1.5;
	public static final double CROWN_INNER = 4;
	public static final double CROWN_OUTER = 7;

	public static final double CHAIN_RADIUS = 1.65;
	public static final double COAL_RADIUS = 2.1;
	public static final double BELL_RADIUS = 5;
	public static final double ARENA_RADIUS = 13;
	public static final int WAVE_TICKS = 20;
	public static final int RUSH_TICKS = 16;
	public static final double RUSH_SPEED = .85;
	public static final double RUSH_RADIUS = 1.45;

	public final int windup;
	final String translation;

	KrampusMove(int ticks) {
		windup = ticks;
		translation = "boss.xmasjolly26.krampus." + name().toLowerCase(Locale.ROOT);
	}

	// Four possible flanks, shared by the warning rings and the spawn search.
	static List<Vec3> summonMarks(Vec3 origin) {
		return List.of(origin.add(3, 0, 0), origin.add(-3, 0, 0), origin.add(0, 0, 3), origin.add(0, 0, -3));
	}

	public static double coalHeight(double progress) {
		return .35 + 5 * (1 - progress * progress);
	}

	public static double waveRadius(int tick) {
		return tick * .55;
	}

	/** Leave diagonal escape routes, even in the five-point pattern. */
	public static List<Vec3> coalMarks(Vec3 aim, boolean cross) {
		Vec3 left = aim.add(-4, 0, 0);
		Vec3 right = aim.add(4, 0, 0);
		return cross ? List.of(aim, left, right, aim.add(0, 0, -4), aim.add(0, 0, 4))
				: List.of(aim, left, right);
	}
}
