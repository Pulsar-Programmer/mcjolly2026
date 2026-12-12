package net.christmasmc.christmas.mixin;

import java.util.UUID;

import net.christmasmc.christmas.advent.AdventTools;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
abstract class AdventProjectileMixin {
	@Inject(method = "onHit", at = @At("HEAD"))
	private void christmas$impact(HitResult hit, CallbackInfo callback) {
		AdventTools.impact((Projectile) (Object) this, hit);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void christmas$home(CallbackInfo callback) {
		Projectile shot = (Projectile) (Object) this;
		if (!shot.entityTags().contains("christmas.starlight") || !(shot.level() instanceof ServerLevel level)) return;
		level.sendParticles(ParticleTypes.END_ROD, shot.getX(), shot.getY(), shot.getZ(), 2, .08, .08, .08, .015);
		if (shot.tickCount > 60) { shot.discard(); return; }
		for (String tag : shot.entityTags()) {
			if (tag.startsWith("christmas.target.") && level.getEntity(UUID.fromString(tag.substring(17))) instanceof LivingEntity target
					&& target.isAlive()) {
				var aim = target.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(1.35);
				shot.setDeltaMovement(shot.getDeltaMovement().lerp(aim, 0.24));
				shot.syncVelocity = true;
				return;
			}
		}
	}
}
