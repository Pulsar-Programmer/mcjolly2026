package net.christmasmc.christmas.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;

public class ChristmasGameTests {
	private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

	/** Every mob and the sleigh can be spawned without crashing. */
	@GameTest
	public void mobsSpawn(GameTestHelper helper) {
		helper.spawn(ModEntities.ELF, new BlockPos(1, 1, 1));
		helper.spawn(ModEntities.REINDEER, new BlockPos(3, 1, 3));
		helper.spawn(ModEntities.KRAMPUS, new BlockPos(5, 1, 5));
		helper.spawn(ModEntities.SLEIGH, new BlockPos(1, 1, 5));

		helper.succeedWhen(() -> {
			helper.assertEntityPresent(ModEntities.ELF);
			helper.assertEntityPresent(ModEntities.REINDEER);
			helper.assertEntityPresent(ModEntities.KRAMPUS);
			helper.assertEntityPresent(ModEntities.SLEIGH);
		});
	}

	/** Spawn items carry the entity type used when the player places them. */
	@GameTest
	public void spawnItemsTargetTheirEntities(GameTestHelper helper) {
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.ELF_SPAWN_EGG), ModEntities.ELF), "Elf egg should spawn an elf");
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.REINDEER_SPAWN_EGG), ModEntities.REINDEER), "Reindeer egg should spawn a reindeer");
		helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ModItems.KRAMPUS_SPAWN_EGG), ModEntities.KRAMPUS), "Krampus egg should spawn Krampus");
		helper.assertTrue(TypedEntityData.getType(new ItemStack(ModItems.SLEIGH)) == ModEntities.SLEIGH, "Sleigh item should place a sleigh");
		helper.succeed();
	}

	/** Our tag file lets saddles go on reindeer. */
	@GameTest
	public void reindeerTakesSaddle(GameTestHelper helper) {
		ReindeerEntity reindeer = helper.spawn(ModEntities.REINDEER, ORIGIN);
		helper.assertTrue(reindeer.is(EntityTypeTags.CAN_EQUIP_SADDLE), "Reindeer should be in #minecraft:can_equip_saddle");
		helper.succeed();
	}

	/** A present keeps what you put in it and drops it when broken. */
	@GameTest
	public void presentDropsContents(GameTestHelper helper) {
		helper.setBlock(ORIGIN, ModBlocks.RED_PRESENT);
		PresentBlockEntity present = helper.getBlockEntity(ORIGIN, PresentBlockEntity.class);
		present.setItem(0, new ItemStack(Items.DIAMOND));
		helper.assertTrue(!present.isEmpty(), "Present should hold the diamond");

		helper.destroyBlock(ORIGIN);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.DIAMOND, ORIGIN, 2.0));
	}

	/** Hot cocoa thaws a freezing mob and gives Regeneration. */
	@GameTest
	public void hotCocoaThaws(GameTestHelper helper) {
		Pig pig = helper.spawn(EntityTypes.PIG, ORIGIN);
		pig.setTicksFrozen(100);

		ModItems.HOT_COCOA.finishUsingItem(new ItemStack(ModItems.HOT_COCOA), helper.getLevel(), pig);

		helper.assertTrue(pig.getTicksFrozen() == 0, "Hot cocoa should clear freezing");
		helper.assertTrue(pig.hasEffect(MobEffects.REGENERATION), "Hot cocoa should give Regeneration");
		helper.succeed();
	}

	/** Candy cane gives Speed. */
	@GameTest
	public void candyCaneGivesSpeed(GameTestHelper helper) {
		Pig pig = helper.spawn(EntityTypes.PIG, ORIGIN);
		ModItems.CANDY_CANE.finishUsingItem(new ItemStack(ModItems.CANDY_CANE), helper.getLevel(), pig);
		helper.assertTrue(pig.hasEffect(MobEffects.SPEED), "Candy cane should give Speed");
		helper.succeed();
	}

	/** Every recipe file loaded. */
	@GameTest
	public void recipesLoad(GameTestHelper helper) {
		String[] recipes = {
				"candy_cane", "hot_cocoa", "gingerbread_cookie", "gingerbread_block", "gingerbread_stairs",
				"gingerbread_slab", "red_ornament", "green_ornament", "blue_ornament", "gold_ornament",
				"red_present", "green_present", "blue_present", "fairy_lights", "frost_sword", "sleigh"
		};

		for (String name : recipes) {
			var key = ResourceKey.create(Registries.RECIPE, ChristmasMod.id(name));
			helper.assertTrue(helper.getLevel().recipeAccess().byKey(key).isPresent(), "Missing recipe christmas:" + name);
		}

		helper.succeed();
	}
}
