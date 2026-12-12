package net.christmasmc.christmas.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import net.christmasmc.christmas.ChristmasMod;

public final class ModSounds {
	/** Sleigh-bell jingle with a little pop, played when a present is opened. */
	public static final SoundEvent PRESENT_OPEN = register("block.present.open");
	/** Short sleigh-bell jingle, played when an elf trades. */
	public static final SoundEvent JINGLE = register("entity.elf.jingle");
	public static final SoundEvent SANTA_LAUGH = register("entity.santa.laugh");
	public static final SoundEvent SLEIGH_HOP = register("entity.sleigh.hop");

	public static final SoundEvent KRAMPUS_CHAIN = register("entity.krampus.chain");
	public static final SoundEvent KRAMPUS_TOLL = register("entity.krampus.toll");
	public static final SoundEvent KRAMPUS_FALL = register("entity.krampus.fall");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = ChristmasMod.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
