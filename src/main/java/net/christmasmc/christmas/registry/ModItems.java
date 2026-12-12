package net.christmasmc.christmas.registry;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.item.HotCocoaItem;

public final class ModItems {
	public static final TagKey<Item> REPAIRS_FROST_SWORD = TagKey.create(Registries.ITEM, ChristmasMod.id("repairs_frost_sword"));

	/** Between diamond and netherite: a boss reward should feel like one. */
	public static final ToolMaterial FROST_MATERIAL = new ToolMaterial(
			BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
			1800, // durability
			8.5f, // mining speed
			3.5f, // attack damage bonus
			18, // enchantability
			REPAIRS_FROST_SWORD
	);

	// Candy cane: 2 sugar + red dye. Speed I for 10 seconds.
	public static final Item CANDY_CANE = register("candy_cane", Item::new, new Item.Properties()
			.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2f).alwaysEdible().build(),
					Consumables.defaultFood()
							.consumeSeconds(1.0f)
							.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SPEED, 10 * 20, 0), 1.0f))
							.build()));

	// Hot cocoa: cocoa beans + milk bucket + bowl. Thaws you out and gives Regeneration I.
	public static final Item HOT_COCOA = register("hot_cocoa", HotCocoaItem::new, new Item.Properties()
			.stacksTo(1)
			.usingConvertsTo(Items.BOWL)
			.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).alwaysEdible().build(),
					Consumables.defaultDrink()
							.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 10 * 20, 0), 1.0f))
							.build()));

	// Gingerbread cookie: 2 wheat + sugar + honey bottle makes 4. Eats as fast as a vanilla cookie.
	public static final Item GINGERBREAD_COOKIE = register("gingerbread_cookie", Item::new, new Item.Properties()
			.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.2f).build(),
					Consumables.defaultFood().consumeSeconds(0.8f).build()));

	// Mob drops and crafting ingredients.
	public static final Item ANTLER = register("antler", Item::new, new Item.Properties());
	public static final Item KRAMPUS_CHAIN = register("krampus_chain", Item::new, new Item.Properties().rarity(Rarity.RARE));

	// Frost sword: slows and chills whatever it hits (see ModEvents).
	public static final Item FROST_SWORD = register("frost_sword", Item::new, new Item.Properties()
			.sword(FROST_MATERIAL, 3.0f, -2.4f)
			.rarity(Rarity.EPIC));

	// Sleigh: a two-seat vehicle that rides like a boat but glides quickly over snow.
	public static final Item SLEIGH = register("sleigh", BoatItem::new, new Item.Properties().stacksTo(1).spawns(ModEntities.SLEIGH));

	public static final Item LOST_SACK = register("lost_sack", Item::new, new Item.Properties().stacksTo(1));
	public static final Item CHRISTMAS_PARCEL = register("christmas_parcel", Item::new, new Item.Properties().stacksTo(1));
	public static final Item SLEIGH_BELL = register("sleigh_bell", Item::new, new Item.Properties().stacksTo(1));
	public static final Item FESTIVE_HARNESS = register("festive_harness", Item::new, new Item.Properties().stacksTo(1));

	// Spawn eggs.
	public static final Item ELF_SPAWN_EGG = register("elf_spawn_egg", SpawnEggItem::new, new Item.Properties().spawns(ModEntities.ELF));
	public static final Item REINDEER_SPAWN_EGG = register("reindeer_spawn_egg", SpawnEggItem::new, new Item.Properties().spawns(ModEntities.REINDEER));
	public static final Item KRAMPUS_SPAWN_EGG = register("krampus_spawn_egg", SpawnEggItem::new, new Item.Properties().spawns(ModEntities.KRAMPUS));

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ChristmasMod.id(name));
		Item item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void initialize() {
		ModEntities.setSleighItem(SLEIGH);
	}
}
