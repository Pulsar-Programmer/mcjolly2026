package net.christmasmc.christmas.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import net.fabricmc.api.ClientModInitializer;

import net.christmasmc.christmas.client.renderer.ElfRenderer;
import net.christmasmc.christmas.client.renderer.KrampusRenderer;
import net.christmasmc.christmas.client.renderer.ReindeerRenderer;
import net.christmasmc.christmas.registry.ModEntities;

public class ChristmasModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModModelLayers.register();

		registerRenderer(ModEntities.ELF, ElfRenderer::new);
		registerRenderer(ModEntities.REINDEER, ReindeerRenderer::new);
		registerRenderer(ModEntities.KRAMPUS, KrampusRenderer::new);
		registerRenderer(ModEntities.SLEIGH, context -> new BoatRenderer(context, ModModelLayers.SLEIGH));
	}

	private static <T extends Entity> void registerRenderer(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, EntityType.getKey(type), renderer);
	}
}
