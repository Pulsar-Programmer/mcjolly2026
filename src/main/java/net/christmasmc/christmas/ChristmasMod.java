package net.christmasmc.christmas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.GrapplePayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import net.fabricmc.api.ModInitializer;

import net.christmasmc.christmas.registry.ModBlockEntities;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModCreativeTab;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModEvents;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModSounds;
import net.christmasmc.christmas.world.HolidayExploration;
import net.christmasmc.christmas.world.ModSpawns;

public class ChristmasMod implements ModInitializer {
	public static final String MOD_ID = "xmasjolly26";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		AdventSchedule.initialize();
		PayloadTypeRegistry.clientboundPlay().register(GrapplePayload.TYPE, GrapplePayload.CODEC);
		ModSounds.initialize();
		ModEntities.initialize();
		ModBlocks.initialize();
		net.christmasmc.christmas.advent.AdventContent.initialize();
		net.christmasmc.christmas.advent.AdventStorage.initialize();
		net.christmasmc.christmas.advent.GiftWrapperMenu.initialize();
		net.christmasmc.christmas.advent.ToymakerMenu.initialize();
		net.christmasmc.christmas.advent.WishMenu.initialize();
		net.christmasmc.christmas.advent.AdventEntities.initialize();
		net.christmasmc.christmas.advent.AdventEvents.initialize();
		net.christmasmc.christmas.advent.AdventWorld.initialize();
		ModBlockEntities.initialize();
		ModItems.initialize();
		ModCreativeTab.initialize();
		ModEvents.initialize();
		ModSpawns.initialize();
		HolidayExploration.initialize();

		LOGGER.info("Ho ho ho! Christmas mod loaded.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
