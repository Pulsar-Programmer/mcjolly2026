package net.christmasmc.christmas.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.christmasmc.christmas.ChristmasMod;

public final class ModCreativeTab {
	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), ChristmasMod.id("christmas"));

	public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
			.icon(() -> new ItemStack(ModItems.CANDY_CANE))
			.title(Component.translatable("itemGroup.christmas"))
			.displayItems((params, output) -> {
				output.accept(ModItems.CANDY_CANE);
				output.accept(ModItems.HOT_COCOA);
				output.accept(ModItems.GINGERBREAD_COOKIE);
				output.accept(ModBlocks.RED_ORNAMENT);
				output.accept(ModBlocks.GREEN_ORNAMENT);
				output.accept(ModBlocks.BLUE_ORNAMENT);
				output.accept(ModBlocks.GOLD_ORNAMENT);
				output.accept(ModBlocks.FAIRY_LIGHTS);
				output.accept(ModBlocks.RED_PRESENT);
				output.accept(ModBlocks.GREEN_PRESENT);
				output.accept(ModBlocks.BLUE_PRESENT);
				output.accept(ModBlocks.GINGERBREAD_BLOCK);
				output.accept(ModBlocks.GINGERBREAD_STAIRS);
				output.accept(ModBlocks.GINGERBREAD_SLAB);
				output.accept(ModItems.ANTLER);
				output.accept(ModItems.KRAMPUS_CHAIN);
				output.accept(ModItems.FROST_SWORD);
				output.accept(ModItems.SLEIGH);
				output.accept(ModItems.ELF_SPAWN_EGG);
				output.accept(ModItems.REINDEER_SPAWN_EGG);
				output.accept(ModItems.KRAMPUS_SPAWN_EGG);
				var original = java.util.Set.of("candy_cane", "hot_cocoa", "gingerbread_cookie", "red_ornament",
						"green_ornament", "blue_ornament", "gold_ornament", "fairy_lights", "red_present", "green_present",
						"blue_present", "gingerbread_block", "gingerbread_stairs", "gingerbread_slab", "antler",
						"krampus_chain", "frost_sword", "sleigh", "elf_spawn_egg", "reindeer_spawn_egg", "krampus_spawn_egg");
				BuiltInRegistries.ITEM.stream().filter(item -> {
					var id = BuiltInRegistries.ITEM.getKey(item);
					return id.getNamespace().equals(ChristmasMod.MOD_ID) && !original.contains(id.getPath());
				}).sorted(java.util.Comparator.comparingInt(item -> net.christmasmc.christmas.advent.AdventSchedule
						.itemDay(BuiltInRegistries.ITEM.getKey(item)))).forEach(output::accept);
			})
			.build();

	private ModCreativeTab() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, TAB);
	}
}
