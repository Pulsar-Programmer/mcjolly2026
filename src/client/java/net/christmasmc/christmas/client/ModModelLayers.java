package net.christmasmc.christmas.client;

import net.minecraft.client.model.geom.ModelLayerLocation;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.model.ElfModel;
import net.christmasmc.christmas.client.model.SantaModel;
import net.christmasmc.christmas.client.model.KrampusModel;
import net.christmasmc.christmas.client.model.NutcrackerLayer;
import net.christmasmc.christmas.client.model.ReindeerModel;
import net.christmasmc.christmas.client.model.SleighModel;

public final class ModModelLayers {
	public static final ModelLayerLocation ELF = main("elf");
	public static final ModelLayerLocation SANTA = main("santa");
	public static final ModelLayerLocation NUTCRACKER = main("nutcracker_sentinel");
	public static final ModelLayerLocation REINDEER = main("reindeer");
	public static final ModelLayerLocation KRAMPUS = main("krampus");
	public static final ModelLayerLocation SLEIGH = main("sleigh");

	private ModModelLayers() {
	}

	private static ModelLayerLocation main(String path) {
		return new ModelLayerLocation(ChristmasMod.id(path), "main");
	}

	static void register() {
		EntityModelLayerRegistry.registerModelLayer(ELF, ElfModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(SANTA, SantaModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(NUTCRACKER, NutcrackerLayer::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(REINDEER, ReindeerModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(KRAMPUS, KrampusModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(SLEIGH, SleighModel::createBodyLayer);
	}
}
