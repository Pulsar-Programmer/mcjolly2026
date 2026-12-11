package net.christmasmc.christmas.world;

import java.util.function.Predicate;

import net.minecraft.world.entity.MobCategory;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;

import net.christmasmc.christmas.registry.ModEntities;

/** Adds the Christmas mobs to snowy overworld biomes (snowy plains, snowy taiga, groves, ice spikes and so on). */
public final class ModSpawns {
	private ModSpawns() {
	}

	public static void initialize() {
		Predicate<BiomeSelectionContext> snowy = BiomeSelectors.foundInOverworld()
				.and(BiomeSelectors.tag(ConventionalBiomeTags.IS_SNOWY));

		// Elves: only actually spawn inside villages (see ElfEntity#checkElfSpawnRules).
		BiomeModifications.addSpawn(snowy, MobCategory.CREATURE, ModEntities.ELF, 10, 1, 3);
		// Reindeer: small herds, like other grazing animals.
		BiomeModifications.addSpawn(snowy, MobCategory.CREATURE, ModEntities.REINDEER, 8, 2, 4);
		// Krampus: a low weight plus an extra 1-in-6 roll makes it rare (see KrampusEntity#checkKrampusSpawnRules).
		BiomeModifications.addSpawn(snowy, MobCategory.MONSTER, ModEntities.KRAMPUS, 3, 1, 1);
	}
}
