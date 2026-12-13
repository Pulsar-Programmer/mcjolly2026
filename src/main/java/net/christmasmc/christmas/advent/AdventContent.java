package net.christmasmc.christmas.advent;

import java.util.function.Function;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.FairyLightsBlock;
import net.christmasmc.christmas.block.OrnamentBlock;
import net.christmasmc.christmas.block.PresentBlock;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.FrostEffects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class AdventContent {
	public static final Block PEPPERMINT_ORE = block("peppermint_ore", Block::new, Blocks.COAL_ORE);
	public static final Block PERMAFROST_ORE = block("permafrost_ore", Block::new, Blocks.DIAMOND_ORE);
	public static final Block SNOWGLOBE = ModBlocks.register("snowglobe",
			AdventDecor.SnowglobeBlock::new, Properties.ofFullCopy(Blocks.GLASS).noOcclusion());
	public static final Block GINGERBREAD_DOOR = block("gingerbread_door", AdventDecor.FrostedDoor::new, Blocks.OAK_DOOR);
	public static final Block GINGERBREAD_TRAPDOOR = block("gingerbread_trapdoor", AdventDecor.FrostedTrapdoor::new, Blocks.OAK_TRAPDOOR);
	public static final Block GINGERBREAD_FENCE = block("gingerbread_fence", AdventDecor.FrostedFence::new, Blocks.OAK_FENCE);
	public static final Block CANDY_CANE_PILLAR = block("candy_cane_pillar", RotatedPillarBlock::new, Blocks.OAK_LOG);
	public static final Block PEPPERMINT_TORCH = block("peppermint_torch", p -> new TorchBlock(ParticleTypes.FLAME, p), Blocks.TORCH);
	public static final Block GUMDROP = ModBlocks.register("gumdrop_block", AdventDecor.GumdropBlock::new,
			Properties.ofFullCopy(Blocks.HONEY_BLOCK).noOcclusion());
	public static final Block WREATH = block("pine_wreath", FairyLightsBlock::new, ModBlocks.FAIRY_LIGHTS);
	public static final Block GARLAND = block("garland", p -> new ChainBlock(p), Blocks.IRON_CHAIN);
	public static final Block TOPPER = ModBlocks.register("star_tree_topper", AdventDecor.TopperBlock::new,
			Properties.ofFullCopy(ModBlocks.GOLD_ORNAMENT).lightLevel(state -> 13));
	public static final Block WORKBENCH = block("toymakers_workbench", AdventDecor.WorkbenchBlock::new, Blocks.CRAFTING_TABLE);
	public static final Block GOLDEN_PRESENT = block("golden_present", PresentBlock::new, ModBlocks.RED_PRESENT);
	public static final Block STOCKING = block("holiday_stocking", AdventStorage.StockingBlock::new, ModBlocks.FAIRY_LIGHTS);
	public static final Block CHIMNEY = block("chimney", AdventDecor.ChimneyBlock::new, Blocks.BRICKS);
	public static final Block FIREPLACE = ModBlocks.register("fireplace_brick", Block::new,
			Properties.ofFullCopy(Blocks.BRICKS).lightLevel(state -> 12));
	public static final Block WRAPPER = block("gift_wrapper", AdventStorage.WrapperBlock::new, Blocks.BARREL);

	public static final Item PEPPERMINT_CRYSTAL = item("peppermint_crystal");
	public static final Item PEPPERMINT_SHARD = item("peppermint_shard");
	public static final Item FROSTED_SUGAR = item("frosted_sugar");
	public static final Item SPICED_COCOA = item("spiced_cocoa", new Item.Properties().stacksTo(1)
			.usingConvertsTo(net.minecraft.world.item.Items.BOWL).food(
					new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(.75f).alwaysEdible().build(),
					net.minecraft.world.item.component.Consumables.defaultDrink().onConsume(
							new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
									new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 280, 0), 1)).build()));

	public static final Item PIPING_BAG = item("piping_bag", new Item.Properties().stacksTo(1));
	public static final Item WORKSHOP_COIN = item("workshop_coin");
	public static final Item WINTER_SPICE = item("winter_spice");
	public static final ColorCollection<Item> WRAPPING_PAPERS = ColorCollection.NAMES.map(color -> item(color + "_wrapping_paper"));
	public static final Item GOLD_WRAPPING_PAPER = item("gold_wrapping_paper");
	// Preserve existing stacks from the old red-dye recipe.
	public static final Item LEGACY_PAPER = item("wrapping_paper");
	public static final java.util.Map<Item, Block> PAPER_TO_PRESENT = paperToPresent();

	private static java.util.Map<Item, Block> paperToPresent() {
		var styles = new java.util.HashMap<Item, Block>();
		ColorCollection.zipApply(WRAPPING_PAPERS, ModBlocks.PRESENTS, styles::put);
		styles.put(GOLD_WRAPPING_PAPER, GOLDEN_PRESENT);
		styles.put(LEGACY_PAPER, ModBlocks.RED_PRESENT);
		return java.util.Map.copyOf(styles);
	}

	public static final Item RIBBON = item("ribbon");
	public static final Item ANTLER_CROWN = armor("antler_crown", ArmorType.HELMET);
	public static final Item STARLIGHT_CARROT = item("starlight_carrot");
	public static final Item REINDEER_HARNESS = item("reindeer_harness");
	public static final Item JINGLE_BELL_BUMPER = item("jingle_bell_bumper");
	public static final Item GIFT_SACK = item("gift_sack");
	public static final Item CRYO_INGOT = item("cryo_ingot");
	public static final Item CRYO_HELMET = armor("cryo_helmet", ArmorType.HELMET);
	public static final Item CRYO_CHESTPLATE = armor("cryo_chestplate", ArmorType.CHESTPLATE);
	public static final Item CRYO_LEGGINGS = armor("cryo_leggings", ArmorType.LEGGINGS);
	public static final Item CRYO_BOOTS = armor("cryo_boots", ArmorType.BOOTS);
	public static final Item ICICLE_BOW = ModItems.register("icicle_bow", AdventTools.IcicleBow::new, new Item.Properties().durability(512).enchantable(1));
	public static final Item SNOWBALL_CANNON = tool("snowball_cannon");
	public static final Item NUTCRACKER_KIT = item("nutcracker_kit");
	public static final Item GINGERBREAD_GOLEM_KIT = item("gingerbread_golem_kit");
	public static final Item CHAIN_GRAPPLE = tool("chain_grapple");
	public static final Item CURSED_COAL = item("cursed_coal", new Item.Properties().component(
			net.minecraft.core.component.DataComponents.COOKING_FUEL, new net.minecraft.world.item.component.CookingFuel(
					new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(6400),
					new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1))));
	public static final Item FROSTBITE_POTION = ModItems.register("frostbite_potion",
			AdventTools.FrostbitePotion::new, new Item.Properties().stacksTo(1));
	public static final Item NORTH_POLE_COMPASS = tool("north_pole_compass");
	public static final Item STARDUST = item("stardust");
	public static final Block MILK_AND_COOKIES = ModBlocks.register("milk_and_cookies", AdventDecor.TreatPlateBlock::new,
			Properties.of().noOcclusion().strength(.1f));
	public static final Item SANTA_HAT = armor("santa_hat", ArmorType.HELMET);
	public static final Item SANTA_COAT = armor("santa_coat", ArmorType.CHESTPLATE);
	public static final Item SANTA_PANTS = armor("santa_pants", ArmorType.LEGGINGS);
	public static final Item SANTA_BOOTS = armor("santa_boots", ArmorType.BOOTS);
	public static final Item NORTH_STAR_STAFF = tool("north_star_staff");
	public static final Item STARLIGHT_BLADE = ModItems.register("starlight_blade", AdventTools.Tool::new,
			new Item.Properties().sword(net.minecraft.world.item.ToolMaterial.NETHERITE, 5, -2.4f));
	public static final Item MIRACLE_BELL = tool("miracle_bell");
	public static final Item GOLDEN_BELL = item("golden_bell");

	public static final net.minecraft.core.Holder<MobEffect> COZY = Registry.registerForHolder(
			BuiltInRegistries.MOB_EFFECT, ChristmasMod.id("cozy"), new CozyEffect());

	private static final class CozyEffect extends MobEffect {
		private CozyEffect() { super(MobEffectCategory.BENEFICIAL, 0xffc674); }
		@Override public void onEffectStarted(net.minecraft.world.entity.LivingEntity entity, int amplifier) {
			FrostEffects.thaw(entity);
		}
		@Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return duration % 40 == 0; }
		@Override public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LivingEntity entity, int amplifier) {
			entity.setTicksFrozen(0);
			if (entity.getHealth() < entity.getMaxHealth()) entity.heal(1);
			return true;
		}
	}

	private AdventContent() {}
	public static void initialize() {}

	public static boolean is(ItemStack stack, String id) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(ChristmasMod.id(id));
	}

	private static Block block(String name, Function<Properties, Block> factory, Block base) {
		return ModBlocks.register(name, factory, Properties.ofFullCopy(base));
	}

	private static Item armor(String name, ArmorType type) {
		boolean cryo = name.startsWith("cryo_");
		String asset = cryo ? "cryo" : name.startsWith("santa_") ? "santa" : "antler";
		var base = cryo ? ArmorMaterials.DIAMOND : ArmorMaterials.GOLD;
		var repair = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
				ChristmasMod.id("repairs_" + asset));
		var key = net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, ChristmasMod.id(asset));
		var material = new net.minecraft.world.item.equipment.ArmorMaterial(base.durability(), base.defense(),
				base.enchantmentValue(), base.equipSound(), base.toughness(), base.knockbackResistance(), repair, key);
		return item(name, new Item.Properties().humanoidArmor(material, type));
	}

	private static Item tool(String name) {
		return ModItems.register(name, AdventTools.Tool::new, new Item.Properties().stacksTo(1));
	}

	private static Item item(String name) { return item(name, new Item.Properties()); }
	private static Item item(String name, Item.Properties properties) {
		return ModItems.register(name, Item::new, properties);
	}
}
