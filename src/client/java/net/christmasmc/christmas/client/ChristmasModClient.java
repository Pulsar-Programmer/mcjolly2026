package net.christmasmc.christmas.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.christmasmc.christmas.client.renderer.ElfRenderer;
import net.christmasmc.christmas.client.renderer.KrampusRenderer;
import net.christmasmc.christmas.client.renderer.ReindeerRenderer;
import net.christmasmc.christmas.client.renderer.SleighRenderer;
import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModEntities;

public class ChristmasModClient implements ClientModInitializer {
	private SleighEntity drivenSleigh;

	@Override
	public void onInitializeClient() {
		ModModelLayers.register();

		registerRenderer(ModEntities.ELF, ElfRenderer::new);
		registerRenderer(ModEntities.REINDEER, ReindeerRenderer::new);
		registerRenderer(ModEntities.KRAMPUS, KrampusRenderer::new);
		registerRenderer(ModEntities.SLEIGH, SleighRenderer::new);
		ClientTickEvents.START_CLIENT_TICK.register(this::driveSleigh);
	}

	private void driveSleigh(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || !(player.getControlledVehicle() instanceof SleighEntity sleigh)) {
			this.drivenSleigh = null;
			return;
		}
		sleigh.setDriverInput(player.input.keyPresses);
		if (this.drivenSleigh != sleigh) {
			player.sendOverlayMessage(Component.translatable("entity.christmas.sleigh.controls",
					client.options.keyUp.getTranslatedKeyMessage(), client.options.keyLeft.getTranslatedKeyMessage(),
					client.options.keyRight.getTranslatedKeyMessage(), client.options.keyDown.getTranslatedKeyMessage(),
					client.options.keyJump.getTranslatedKeyMessage(), client.options.keyShift.getTranslatedKeyMessage()));
			this.drivenSleigh = sleigh;
		}
	}

	private static <T extends Entity> void registerRenderer(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, EntityType.getKey(type), renderer);
	}
}
