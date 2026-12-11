package net.christmasmc.christmas.client;

import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;

import net.fabricmc.api.ClientModInitializer;

import net.christmasmc.christmas.client.renderer.ElfRenderer;
import net.christmasmc.christmas.client.renderer.KrampusRenderer;
import net.christmasmc.christmas.client.renderer.ReindeerRenderer;
import net.christmasmc.christmas.registry.ModEntities;

public class ChristmasModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModModelLayers.register();

		EntityRenderers.register(ModEntities.ELF, ElfRenderer::new);
		EntityRenderers.register(ModEntities.REINDEER, ReindeerRenderer::new);
		EntityRenderers.register(ModEntities.KRAMPUS, KrampusRenderer::new);
		EntityRenderers.register(ModEntities.SLEIGH, context -> new BoatRenderer(context, ModModelLayers.SLEIGH));
	}
}
