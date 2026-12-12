package net.christmasmc.christmas.registry;

import java.util.List;
import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.ChristmasTreeBlock;
import net.christmasmc.christmas.block.FairyLightsBlock;
import net.christmasmc.christmas.block.OrnamentBlock;
import net.christmasmc.christmas.block.PresentBlock;

public final class ModBlocks {
	// Presents: hold 27 stacks like a chest and burst into confetti when opened.
	public static final ColorCollection<Block> PRESENTS = ColorCollection.zipMap(ColorCollection.NAMES,
			MapColor.DYE_TO_DEFAULT_COLOR, (color, mapColor) ->
					register(color + "_present", PresentBlock::new, presentProperties(mapColor)));
	public static final Block RED_PRESENT = PRESENTS.red();
	public static final Block GREEN_PRESENT = PRESENTS.green();
	public static final Block BLUE_PRESENT = PRESENTS.blue();

	// Gingerbread building set.
	public static final Block GINGERBREAD_BLOCK = register("gingerbread_block", net.christmasmc.christmas.advent.AdventDecor.FrostedBlock::new, gingerbreadProperties());
	public static final Block GINGERBREAD_STAIRS = register("gingerbread_stairs",
			props -> new net.christmasmc.christmas.advent.AdventDecor.FrostedStairs(GINGERBREAD_BLOCK.defaultBlockState(), props), gingerbreadProperties());
	public static final Block GINGERBREAD_SLAB = register("gingerbread_slab", net.christmasmc.christmas.advent.AdventDecor.FrostedSlab::new, gingerbreadProperties());

	// Fairy lights: a thin glowing strand that hangs on walls like a ladder.
	public static final Block FAIRY_LIGHTS = register("fairy_lights", FairyLightsBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_YELLOW)
					.strength(0.2f)
					.sound(BlockSoundSets.WOOL)
					.lightLevel(state -> 10)
					.noOcclusion());

	// Ornaments: small glass baubles that stand on blocks or hang beneath them, with a faint glow.
	public static final Block RED_ORNAMENT = ornament("red", MapColor.COLOR_RED);
	public static final Block GREEN_ORNAMENT = ornament("green", MapColor.COLOR_GREEN);
	public static final Block BLUE_ORNAMENT = ornament("blue", MapColor.COLOR_BLUE);
	public static final Block GOLD_ORNAMENT = ornament("gold", MapColor.GOLD);

	// Persisted tree color IDs are one-based. Keep the first four in legacy order and append new colors.
	public static final List<Block> ORNAMENTS = List.of(
			RED_ORNAMENT, GREEN_ORNAMENT, BLUE_ORNAMENT, GOLD_ORNAMENT,
			ornament("white", MapColor.SNOW),
			ornament("orange", MapColor.COLOR_ORANGE),
			ornament("magenta", MapColor.COLOR_MAGENTA),
			ornament("light_blue", MapColor.COLOR_LIGHT_BLUE),
			ornament("yellow", MapColor.COLOR_YELLOW),
			ornament("lime", MapColor.COLOR_LIGHT_GREEN),
			ornament("pink", MapColor.COLOR_PINK),
			ornament("gray", MapColor.COLOR_GRAY),
			ornament("light_gray", MapColor.COLOR_LIGHT_GRAY),
			ornament("cyan", MapColor.COLOR_CYAN),
			ornament("purple", MapColor.COLOR_PURPLE),
			ornament("brown", MapColor.COLOR_BROWN),
			ornament("black", MapColor.COLOR_BLACK));

	private static Block ornament(String name, MapColor color) {
		return register(name + "_ornament", OrnamentBlock::new, ornamentProperties(color));
	}

	public static final Block CHRISTMAS_TREE = register("christmas_tree", ChristmasTreeBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.6f).sound(BlockSoundSets.WOOD)
					.pushReaction(net.minecraft.world.level.material.PushReaction.POPPED)
					.lightLevel(state -> ChristmasTreeBlock.decorated(state) ? 14 : 10).noOcclusion());

	private ModBlocks() {
	}

	private static BlockBehaviour.Properties presentProperties(MapColor color) {
		return BlockBehaviour.Properties.of()
				.mapColor(color)
				.strength(0.8f)
				.sound(BlockSoundSets.WOOL);
	}

	private static BlockBehaviour.Properties gingerbreadProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BROWN)
				.strength(1.0f, 2.0f)
				.sound(BlockSoundSets.WOOD);
	}

	private static BlockBehaviour.Properties ornamentProperties(MapColor color) {
		return BlockBehaviour.Properties.of()
				.mapColor(color)
				.strength(0.3f)
				.sound(BlockSoundSets.GLASS)
				.lightLevel(state -> 6)
				.noOcclusion();
	}

	public static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		BlockItemId id = BlockItemId.create(ChristmasMod.id(name), ChristmasMod.id(name));
		Block block = factory.apply(properties.setId(id.block()));
		Registry.register(BuiltInRegistries.BLOCK, id.block(), block);

		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}

	public static void initialize() {
	}
}
