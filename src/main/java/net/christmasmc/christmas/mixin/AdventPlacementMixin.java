package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventEvents;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class AdventPlacementMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void christmas$requireDay(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> result) {
		int day = AdventSchedule.itemDay(BuiltInRegistries.ITEM.getKey((BlockItem) (Object) this));
		if (!AdventSchedule.unlocked(context.getLevel(), day)) result.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "place", at = @At("RETURN"))
	private void christmas$niceDecoration(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> result) {
		if (context.getPlayer() instanceof ServerPlayer player && result.getReturnValue().consumesAction()) {
			var item = (BlockItem) (Object) this;
			int day = AdventSchedule.itemDay(BuiltInRegistries.ITEM.getKey(item));
			if (day == 3) AdventEvents.reputation(player, -1);
		}
	}
}
