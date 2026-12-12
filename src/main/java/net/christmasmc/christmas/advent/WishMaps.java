package net.christmasmc.christmas.advent;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

final class WishMaps {
	record Destination(String tag, String translation) {}

	static final Map<String, Destination> DESTINATIONS = Map.ofEntries(
			Map.entry("woodland_mansion_map", new Destination("on_woodland_explorer_maps", "mansion")),
			Map.entry("ocean_monument_map", new Destination("on_ocean_explorer_maps", "monument")),
			Map.entry("buried_treasure_map", new Destination("on_treasure_maps", "buried_treasure")),
			Map.entry("trial_chambers_map", new Destination("on_trial_chambers_maps", "trial_chambers")),
			Map.entry("jungle_explorer_map", new Destination("on_jungle_explorer_maps", "explorer_jungle")),
			Map.entry("swamp_explorer_map", new Destination("on_swamp_explorer_maps", "explorer_swamp")),
			Map.entry("desert_village_map", new Destination("on_desert_village_maps", "village_desert")),
			Map.entry("plains_village_map", new Destination("on_plains_village_maps", "village_plains")),
			Map.entry("savanna_village_map", new Destination("on_savanna_village_maps", "village_savanna")),
			Map.entry("snowy_village_map", new Destination("on_snowy_village_maps", "village_snowy")),
			Map.entry("taiga_village_map", new Destination("on_taiga_village_maps", "village_taiga")));

	private WishMaps() {}

	static Component name(String path) {
		return Component.translatable("filled_map." + DESTINATIONS.get(path).translation());
	}

	/** Resolve every destination before allocating any saved maps. Missing terrain leaves the wish open. */
	static ItemStack prepare(ServerPlayer player, List<ItemStack> gifts) {
		var world = player.level().getServer().overworld();
		Map<ItemStack, BlockPos> targets = new IdentityHashMap<>();
		for (var stack : gifts) {
			if (!stack.is(Items.FILLED_MAP)) continue;
			var name = stack.get(DataComponents.ITEM_NAME);
			for (var entry : DESTINATIONS.entrySet()) {
				if (!name(entry.getKey()).equals(name)) continue;
				var tag = TagKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(entry.getValue().tag()));
				var target = world.findNearestMapStructure(tag, player.blockPosition(), 30, false);
				if (target == null) return stack;
				targets.put(stack, target);
				break;
			}
		}
		for (var stack : gifts) {
			if (!stack.is(Items.FILLED_MAP)) continue;
			var destination = targets.get(stack);
			if (destination == null) {
				stack.set(DataComponents.MAP_ID, MapItem.create(player.level(), player.getBlockX(), player.getBlockZ(),
						(byte) 0, true, false).get(DataComponents.MAP_ID));
			} else {
				stack.set(DataComponents.MAP_ID, MapItem.create(world, destination.getX(), destination.getZ(),
						(byte) 2, true, true).get(DataComponents.MAP_ID));
				MapItem.renderBiomePreviewMap(world, stack);
				MapItemSavedData.addTargetDecoration(stack, destination, "+", MapDecorationTypes.RED_X);
			}
		}
		return ItemStack.EMPTY;
	}
}
