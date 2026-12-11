package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventSchedule;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
abstract class AdventAdvancementsMixin {
	@Shadow private ServerPlayer player;

	@Inject(method = "award", at = @At("HEAD"), cancellable = true)
	private void christmas$requireDay(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> result) {
		if (!AdventSchedule.unlocked(player.level(), AdventSchedule.advancementDay(advancement.id()))) {
			result.setReturnValue(false);
		}
	}
}
