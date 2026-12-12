package net.christmasmc.christmas.advent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

final class WishMaps {
	private WishMaps() {}

	/** Resolve every destination before allocating any saved maps. Missing terrain leaves the wish open. */
	static ItemStack prepare(ServerPlayer player, List<ItemStack> gifts) {
		var world = player.level().getServer().overworld();
		Map<ItemStack, BlockPos> targets = new HashMap<>();
		for (var stack : gifts) {
			if (!(stack.getItem() instanceof MapItem) || stack.is(Items.FILLED_MAP)) continue;
			String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			String tag = switch (path) {
				case "buried_treasure_map" -> "on_treasure_maps";
				case "buried_ancient_city_map" -> "on_ancient_city_maps";
				case "buried_mineshaft_map" -> "on_mineshaft_maps";
				case "warm_ocean_ruins_map" -> "on_ocean_ruin_warm_maps";
				default -> "on_" + path + "s";
			};
			var structures = world.registryAccess().lookupOrThrow(Registries.STRUCTURE).getTags()
					.filter(group -> {
						var id = group.key().location();
						return id.getNamespace().equals("minecraft") && (stack.is(Items.ABANDONED_CAMP_MAP)
								? id.getPath().startsWith("on_abandoned_camp_") : id.getPath().equals(tag));
					}).flatMap(HolderSet::stream).distinct().toList();
			if (structures.isEmpty()) return stack;
			var target = world.findNearestMapStructure(HolderSet.direct(structures), player.blockPosition(), 30, false);
			if (target == null) return stack;
			targets.put(stack, target);
		}
		for (var stack : gifts) {
			if (stack.is(Items.FILLED_MAP)) {
				MapItem.applyNewSavedData(player.level(), stack, player.getBlockX(), player.getBlockZ(), (byte) 0, true, false);
			} else if (targets.containsKey(stack)) {
				var destination = targets.get(stack);
				MapItem.applyNewSavedData(world, stack, destination.getX(), destination.getZ(), (byte) 2, true, true);
				MapItem.renderBiomePreviewMap(world, stack);
				MapItemSavedData.addTargetDecoration(stack, destination, "+", MapDecorationTypes.RED_X);
			}
		}
		return ItemStack.EMPTY;
	}
}
