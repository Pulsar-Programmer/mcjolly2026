package net.christmasmc.christmas.world;

import java.util.function.Predicate;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.registry.ModEntities;

/** Adds Advent ores and Christmas mobs to snowy overworld biomes (snowy plains, snowy taiga, groves, ice spikes and so on). */
public final class ModSpawns {
	private ModSpawns() {
	}

	public static void initialize() {
		Predicate<BiomeSelectionContext> snowy = BiomeSelectors.foundInOverworld()
				.and(BiomeSelectors.tag(ConventionalBiomeTags.IS_SNOWY));

		BiomeModifications.addFeature(snowy, GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, ChristmasMod.id("peppermint_ore")));
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_PEAKS, Biomes.ICE_SPIKES),
				GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, ChristmasMod.id("permafrost_ore")));

		// Elves: only actually spawn inside villages (see ElfEntity#checkElfSpawnRules).
		BiomeModifications.addSpawn(snowy, MobCategory.CREATURE, ModEntities.ELF, 10, 1, 3);
		// Reindeer: small herds, like other grazing animals.
		BiomeModifications.addSpawn(snowy, MobCategory.CREATURE, ModEntities.REINDEER, 8, 2, 4);
		// Krampus: a low weight plus an extra 1-in-6 roll makes it rare (see KrampusEntity#checkKrampusSpawnRules).
		BiomeModifications.addSpawn(snowy, MobCategory.MONSTER, ModEntities.KRAMPUS, 3, 1, 1);
	}
}
