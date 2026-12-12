package net.christmasmc.christmas.registry;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.KrampusMove;

public final class ModEvents {
	private ModEvents() {
	}

	public static void initialize() {
		// Melee hits from Krampus or the frost sword slow the target and chill it as if it stood
		// in powder snow (the frost overlay shows; repeated hits can freeze it fully).
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (blocked || !(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
				return;
			}

			if (attacker instanceof KrampusEntity krampus && krampus.move() == KrampusMove.IDLE) {
				// Krampus's blows: Slowness I for 4 seconds and a heavy chill.
				chill(entity, attacker, 4 * 20, 0, 100);
			} else if (attacker.getMainHandItem().is(ModItems.FROST_SWORD)) {
				// Frost sword: Slowness II for 3 seconds and a light chill.
				chill(entity, attacker, 3 * 20, 1, 60);
			}
		});
	}

	private static void chill(LivingEntity target, LivingEntity attacker, int slownessTicks, int slownessLevel, int freezeTicks) {
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slownessTicks, slownessLevel), attacker);

		if (target.canFreeze()) {
			int frozen = Math.max(target.getTicksFrozen(), 0) + freezeTicks;
			target.setTicksFrozen(Math.min(frozen, target.getTicksRequiredToFreeze() + freezeTicks));
		}
	}
}
