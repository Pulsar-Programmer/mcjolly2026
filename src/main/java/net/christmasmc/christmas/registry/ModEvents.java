package net.christmasmc.christmas.registry;

import net.christmasmc.christmas.FrostEffects;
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
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (blocked || !(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
				return;
			}

			if (attacker instanceof KrampusEntity krampus && krampus.move() == KrampusMove.IDLE) {
				// Krampus's blows: Slowness I for 4 seconds and a heavy chill.
				chill(entity, attacker, 4 * 20, 0, 80);
			} else if (attacker.getMainHandItem().is(ModItems.FROST_SWORD)) {
				// Frost sword: Slowness II for 3 seconds and a light chill.
				chill(entity, attacker, 3 * 20, 1, 30);
			}
		});
	}

	private static void chill(LivingEntity target, LivingEntity attacker, int slownessTicks, int slownessLevel, int freezeTicks) {
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slownessTicks, slownessLevel), attacker);

		FrostEffects.freeze(target, attacker, slownessTicks, freezeTicks);
	}
}
