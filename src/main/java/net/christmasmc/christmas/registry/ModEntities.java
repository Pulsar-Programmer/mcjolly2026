package net.christmasmc.christmas.registry;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.entity.ElfEntity;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.entity.SleighEntity;

public final class ModEntities {
	public static final EntityType<ElfEntity> ELF = register("elf",
			FabricEntityType.Builder.createMob(ElfEntity::new, MobCategory.CREATURE, mob -> mob
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElfEntity::checkElfSpawnRules)
					.defaultAttributes(ElfEntity::createElfAttributes))
					.sized(0.5f, 1.2f)
					.eyeHeight(1.0f)
					.clientTrackingRange(10));

	public static final EntityType<ReindeerEntity> REINDEER = register("reindeer",
			FabricEntityType.Builder.createMob(ReindeerEntity::new, MobCategory.CREATURE, mob -> mob
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
							net.christmasmc.christmas.advent.AdventSchedule.unlocked(level.getLevel(), 3)
									&& Animal.checkAnimalSpawnRules(type, level, reason, pos, random))
					.defaultAttributes(ReindeerEntity::createReindeerAttributes))
					.sized(1.2f, 1.6f)
					.eyeHeight(1.45f)
					.passengerAttachments(1.4f)
					.clientTrackingRange(10));

	public static final EntityType<KrampusEntity> KRAMPUS = register("krampus",
			FabricEntityType.Builder.createMob(KrampusEntity::new, MobCategory.MONSTER, mob -> mob
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, KrampusEntity::checkKrampusSpawnRules)
					.defaultAttributes(KrampusEntity::createKrampusAttributes))
					.sized(1.0f, 2.7f)
					.eyeHeight(2.4f)
					.fireImmune()
					.notInPeaceful()
					.clientTrackingRange(10));

	/** The sleigh needs to know its item to drop it; the item is registered after the entity type. */
	private static final DelayedItem SLEIGH_ITEM = new DelayedItem();

	public static final EntityType<SleighEntity> SLEIGH = register("sleigh",
			EntityType.Builder.<SleighEntity>of((type, level) -> new SleighEntity(type, level, SLEIGH_ITEM), MobCategory.MISC)
					.noLootTable()
					.sized(1.375f, 0.5625f)
					.eyeHeight(0.5625f)
					.clientTrackingRange(10));

	private ModEntities() {
	}

	public static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ChristmasMod.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	static void setSleighItem(Item item) {
		SLEIGH_ITEM.value = item;
	}

	public static void initialize() {
		SleighEntity.initialize();
	}

	private static final class DelayedItem implements Supplier<Item> {
		private Item value = Items.AIR;

		@Override
		public Item get() {
			return this.value;
		}
	}
}
