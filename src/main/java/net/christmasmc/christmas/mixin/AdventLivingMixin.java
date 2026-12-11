package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEvents;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class AdventLivingMixin {
	@Inject(method = "canFreeze", at = @At("HEAD"), cancellable = true)
	private void christmas$cozy(CallbackInfoReturnable<Boolean> result) {
		LivingEntity entity = (LivingEntity) (Object) this;
		if (entity.hasEffect(AdventContent.COZY)) result.setReturnValue(false);
	}

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float christmas$cryoArmor(float amount, ServerLevel level, DamageSource source) {
		LivingEntity entity = (LivingEntity) (Object) this;
		return source.is(DamageTypeTags.IS_FREEZING) && AdventSchedule.unlocked(level, 8)
				&& AdventEvents.cryoSet(entity) ? amount * .25f : amount;
	}
}
