package net.christmasmc.christmas.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.model.ElfModel;
import net.christmasmc.christmas.client.model.KrampusModel;
import net.christmasmc.christmas.client.model.ReindeerModel;

public final class ModModelLayers {
	public static final ModelLayerLocation ELF = main("elf");
	public static final ModelLayerLocation REINDEER = main("reindeer");
	public static final ModelLayerLocation KRAMPUS = main("krampus");
	/** Boat renderers look for their texture at textures/entity/&lt;layer path&gt;.png, so this uses textures/entity/boat/sleigh.png. */
	public static final ModelLayerLocation SLEIGH = main("boat/sleigh");

	private ModModelLayers() {
	}

	private static ModelLayerLocation main(String path) {
		return new ModelLayerLocation(ChristmasMod.id(path), "main");
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(ELF, ElfModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(REINDEER, ReindeerModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(KRAMPUS, KrampusModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(SLEIGH, BoatModel::createBoatModel);
	}
}
