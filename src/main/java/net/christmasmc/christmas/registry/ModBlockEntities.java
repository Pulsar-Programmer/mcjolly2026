package net.christmasmc.christmas.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlockEntity;

public final class ModBlockEntities {
	public static final BlockEntityType<PresentBlockEntity> PRESENT = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ChristmasMod.id("present"),
			FabricBlockEntityTypeBuilder.<PresentBlockEntity>create(PresentBlockEntity::new,
					ModBlocks.RED_PRESENT, ModBlocks.GREEN_PRESENT, ModBlocks.BLUE_PRESENT).build());

	private ModBlockEntities() {
	}

	public static void initialize() {
	}
}
