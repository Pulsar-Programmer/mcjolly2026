package net.christmasmc.christmas.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;

public final class ModBlockEntities {
	public static final BlockEntityType<PresentBlockEntity> PRESENT = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ChristmasMod.id("present"),
			FabricBlockEntityTypeBuilder.<PresentBlockEntity>create(PresentBlockEntity::new,
					ModBlocks.RED_PRESENT, ModBlocks.GREEN_PRESENT, ModBlocks.BLUE_PRESENT,
					net.christmasmc.christmas.advent.AdventContent.GOLDEN_PRESENT,
					net.christmasmc.christmas.advent.AdventContent.STOCKING,
					net.christmasmc.christmas.advent.AdventContent.WRAPPER).build());

	public static final BlockEntityType<ChristmasTreeBlockEntity> CHRISTMAS_TREE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ChristmasMod.id("christmas_tree"),
			FabricBlockEntityTypeBuilder.create(ChristmasTreeBlockEntity::new, ModBlocks.CHRISTMAS_TREE).build());

	private ModBlockEntities() {
	}

	public static void initialize() {
	}
}
