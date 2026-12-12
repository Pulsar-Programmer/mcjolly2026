package net.christmasmc.christmas.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventContent;
import net.minecraft.world.level.block.Block;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;

public final class ModBlockEntities {
	private static Block[] storageBlocks() {
		var blocks = new java.util.ArrayList<>(ModBlocks.PRESENTS.asList());
		blocks.add(AdventContent.GOLDEN_PRESENT);
		blocks.add(AdventContent.STOCKING);
		blocks.add(AdventContent.WRAPPER);
		return blocks.toArray(Block[]::new);
	}

	public static final BlockEntityType<PresentBlockEntity> PRESENT = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ChristmasMod.id("present"),
			FabricBlockEntityTypeBuilder.<PresentBlockEntity>create(PresentBlockEntity::new, storageBlocks()).build());

	public static final BlockEntityType<ChristmasTreeBlockEntity> CHRISTMAS_TREE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ChristmasMod.id("christmas_tree"),
			FabricBlockEntityTypeBuilder.create(ChristmasTreeBlockEntity::new, ModBlocks.CHRISTMAS_TREE).build());

	private ModBlockEntities() {
	}

	public static void initialize() {
	}
}
