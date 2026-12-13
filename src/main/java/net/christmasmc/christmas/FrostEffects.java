package net.christmasmc.christmas;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class FrostEffects {
	private FrostEffects() {}

	public static void freeze(LivingEntity target, Entity source, int duration, int initialTicks) {
		if (!target.canFreeze()) return;
		target.addEffect(new MobEffectInstance(MobEffects.FREEZING, duration), source);
		// Give immediate feedback on impact. Vanilla builds the rest over the effect's lifetime.
		target.freezeForTicks(initialTicks);
	}

	public static void thaw(LivingEntity target) {
		target.removeEffect(MobEffects.FREEZING);
		target.setTicksFrozen(0);
	}
}
