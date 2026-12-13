package net.christmasmc.christmas.entity;

import static net.christmasmc.christmas.entity.KrampusMove.*;

import java.util.HashSet;
import java.util.Set;

import net.christmasmc.christmas.FrostEffects;
import net.christmasmc.christmas.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One attack at a time. Only IDLE hands control back to pursuit and ordinary melee. */
final class KrampusCombat {
	private static final KrampusMove[] HUNT = { CHAIN, QUAKE, CHARGE, COAL, SUMMON };
	private static final KrampusMove[] ROYAL_HUNT = { TOLL_OUT, HELLFIRE, CHARGE, COAL, CHAIN, QUAKE, SUMMON };
	private static final KrampusMove[] MIDNIGHT_HUNT = { CROWN, CHARGE, COAL, HELLFIRE, TOLL_OUT, CHAIN, QUAKE, HELLFIRE, SUMMON };
	private static final String GUARD = "christmas.krampus_guard";
	private static final int GUARD_LIMIT = 4;
	private static final int INTERRUPT_DAMAGE = 12;

	private final KrampusEntity boss;
	private final ServerBossEvent bar;
	private final Set<Integer> struck = new HashSet<>();
	private int cooldown = 10;
	private int next;
	private int age;
	private int repeats;
	private float ritualHealth;

	KrampusCombat(KrampusEntity boss, ServerBossEvent bar) {
		this.boss = boss;
		this.bar = bar;
	}

	void tick(ServerLevel level) {
		LivingEntity target = boss.getTarget();
		KrampusMove move = boss.move();
		if (move == STAGGER || move == RECOVER) {
			hold();
			if (++age >= move.windup) finish();
			return;
		}
		if (target == null || !hostile(target)) {
			if (move != IDLE) finish();
			return;
		}
		if (move == IDLE) {
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			if (boss.distanceToSqr(target) > 32 * 32 || !boss.hasLineOfSight(target)) return;
			choose(level, target);
			return;
		}

		hold();
		faceMark();
		int active = ++age - move.windup;
		if (move == RITUAL) {
			if (remaining() == 0) {
				boss.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 1.4f);
				level.sendParticles(ParticleTypes.FIREWORK, boss.getX(), boss.getY() + 2, boss.getZ(), 36, .7, .7, .7, .1);
				begin(STAGGER, target);
				return;
			}
			updateBar();
		}
		if (active < 0) return;

		switch (move) {
			case SUMMON -> summon(level, target);
			case CHAIN -> pull(level, target);
			case CHARGE -> rush(level, target, active);
			case QUAKE -> wave(level, target, active);
			case COAL -> coal(level, target);
			case HELLFIRE -> hellfire(level, target);
			case CROWN -> crown(level, target);
			case TOLL_OUT, TOLL_IN, RITUAL -> toll(level, target);
		}
	}

	private boolean hostile(LivingEntity victim) {
		return victim.isAlive() && victim.level() == boss.level() && boss.canAttack(victim)
				&& !boss.isAlliedTo(victim) && !victim.isSpectator()
				&& !(victim instanceof Player player && player.isCreative());
	}

	private void choose(ServerLevel level, LivingEntity target) {
		float health = boss.getHealth() / boss.getMaxHealth();
		int phase = boss.isRex() ? (health <= 1f / 3 ? 2 : health <= 2f / 3 ? 1 : 0) : (health <= .5f ? 1 : 0);
		if (phase > boss.phase()) {
			boss.setPhase(phase);
			if (boss.isRex()) next = 0;
			boss.playSound(SoundEvents.RAVAGER_ROAR, 1.5f, .75f);
			repeats = boss.isRex() ? 0 : 1;
			begin(boss.isRex() ? RITUAL : QUAKE, target);
			return;
		}

		// Walk the deck, skipping moves that would whiff at the current distance.
		KrampusMove[] deck = !boss.isRex() ? HUNT : boss.phase() > 0 ? MIDNIGHT_HUNT : ROYAL_HUNT;
		double distance = boss.distanceTo(target);
		for (int i = 0; i < deck.length; i++) {
			KrampusMove move = deck[next];
			next = (next + 1) % deck.length;
			boolean possible = switch (move) {
				case SUMMON -> guardCount(level) < GUARD_LIMIT;
				case CHAIN -> distance > 4 && distance < 16;
				case QUAKE -> distance <= 10;
				case CHARGE -> distance <= 22 && Math.abs(target.getY() - boss.getY()) < 2
						&& target.position().subtract(boss.position()).horizontalDistance() > .5;
				case TOLL_OUT -> distance <= 9;
				case CROWN -> distance <= 11 && Math.abs(target.getY() - boss.getY()) <= 4;
				default -> true;
			};
			if (!possible) continue;
			repeats = switch (move) {
				case HELLFIRE -> boss.phase();
				case TOLL_OUT -> boss.phase() > 0 ? 2 : 1;
				case QUAKE -> boss.phase() > 0 ? 1 : 0;
				case CHARGE -> boss.phase() == 2 ? 1 : 0;
				case COAL -> boss.phase() == 2 || (distance > 22 && boss.phase() > 0) ? 1 : 0;
				default -> 0;
			};
			begin(move, target);
			return;
		}
	}

	private void begin(KrampusMove move, LivingEntity target) {
		age = 0;
		struck.clear();
		hold();
		boss.beginMove(move, target.position());
		if (move == STAGGER && target instanceof net.minecraft.server.level.ServerPlayer player)
			net.christmasmc.christmas.advent.AdventSchedule.progress(player, "off_balance", "stagger");
		if (move != STAGGER && move != RECOVER) faceMark();
		switch (move) {
			case HELLFIRE -> boss.playSound(SoundEvents.BLAZE_SHOOT, 1.5f, 1.5f);
			case SUMMON -> boss.playSound(ModSounds.KRAMPUS_TOLL, 1.6f, .8f);
			case CROWN -> boss.playSound(ModSounds.KRAMPUS_TOLL, 1.8f, .5f);
			case CHAIN -> boss.playSound(ModSounds.KRAMPUS_CHAIN, 1.4f, 1);
			case CHARGE -> boss.playSound(SoundEvents.RAVAGER_ATTACK, 1.3f, .65f);
			case QUAKE -> boss.playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.3f, .6f);
			case COAL -> boss.playSound(SoundEvents.BLAZE_SHOOT, 1.5f, .55f);
			case TOLL_OUT, TOLL_IN -> boss.playSound(SoundEvents.BELL_RESONATE, 1.4f, move == TOLL_OUT ? .7f : 1.3f);
			case RITUAL -> {
				ritualHealth = boss.getHealth();
				boss.playSound(ModSounds.KRAMPUS_TOLL, 1.7f, .65f);
			}
			case STAGGER -> boss.playSound(SoundEvents.RAVAGER_STUNNED, 1, .8f);
		}
		updateBar();
	}

	// Keep the horns pointed down the lane even after running past the target.
	private void faceMark() {
		Vec3 bearing = boss.aim().subtract(boss.origin()).horizontal();
		if (bearing.lengthSqr() < .01) return;
		float yaw = bearing.rotation().y;
		boss.setYRot(yaw);
		boss.setYBodyRot(yaw);
		boss.setYHeadRot(yaw);
		boss.getLookControl().setLookAt(boss.getEyePosition().add(bearing));
	}

	private void hold() {
		boss.getNavigation().stop();
		boss.getMoveControl().setWait();
		boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
	}

	private void finish() {
		cooldown = boss.isRex() ? 18 - 8 * boss.phase() : boss.phase() == 1 ? 24 : 36;
		boss.beginMove(IDLE, boss.position());
		updateBar();
	}

	private void followUp(KrampusMove move, LivingEntity target) {
		if (repeats > 0 && boss.hasLineOfSight(target) && boss.distanceToSqr(target) <= 32 * 32) {
			repeats--;
			begin(move, target);
		} else {
			begin(RECOVER, target);
		}
	}

	private int remaining() {
		return Math.clamp((int) Math.ceil(INTERRUPT_DAMAGE - (ritualHealth - boss.getHealth())), 0, INTERRUPT_DAMAGE);
	}

	void updateBar() {
		KrampusMove move = boss.move();
		bar.setColor(switch (move) {
			case STAGGER -> BossBarColor.GREEN;
			case RITUAL -> BossBarColor.YELLOW;
			default -> boss.isRex() ? (boss.phase() > 0 ? BossBarColor.RED : BossBarColor.PURPLE) : boss.phase() > 0 ? BossBarColor.BLUE : BossBarColor.RED;
		});
		var title = boss.getName().copy();
		if (boss.isRex() && boss.phase() > 0) {
			title.append("  ·  ").append(Component.translatable(boss.phase() == 2
					? "boss.xmasjolly26.krampus.midnight" : "boss.xmasjolly26.krampus.phase_two"));
		}
		if (move != IDLE && move != RECOVER) {
			title.append("  ·  ").append(move == RITUAL
					? Component.translatable(move.translation, remaining()) : Component.translatable(move.translation));
		} else if (!boss.isRex() && boss.phase() > 0) {
			title.append("  ·  ").append(Component.translatable("boss.xmasjolly26.krampus.fury"));
		}
		bar.setName(title);
	}

	private int guardCount(ServerLevel level) {
		return level.getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(32),
				mob -> mob.isAlive() && mob.entityTags().contains(GUARD)).size();
	}

	private void summon(ServerLevel level, LivingEntity target) {
		int remaining = Math.min(boss.isRex() ? 3 : 2, GUARD_LIMIT - guardCount(level));
		int summoned = 0;
		for (Vec3 mark : summonMarks(boss.origin())) {
			if (remaining <= 0) break;
			BlockPos pos = BlockPos.containing(mark).above();
			for (int i = 0; i < 4; i++, pos = pos.below()) {
				if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
				// Lead with an Ice Ball, then a Stray. Rex adds a melee Frostbite.
				var type = summoned == 1 ? EntityTypes.STRAY : EntityTypes.FROSTBITE;
				var box = type.getSpawnAABB(Vec3.atBottomCenterOf(pos));
				if (!level.noCollision(box) || level.containsAnyLiquid(box)
						|| !level.getEntitiesOfClass(LivingEntity.class, box).isEmpty()) break;
				var guard = type.create(level, null, pos, EntitySpawnReason.MOB_SUMMONED, false, false);
				if (guard == null) break;
				guard.addTag(GUARD);
				if (guard.is(EntityTypes.FROSTBITE)) {
					guard.setItemSlot(EquipmentSlot.MAINHAND, summoned == 0 ? new ItemStack(Items.ICE_BALL) : ItemStack.EMPTY);
				}
				guard.setTarget(target);
				if (level.addFreshEntity(guard)) {
					level.sendParticles(ParticleTypes.SNOWFLAKE, guard.getX(), guard.getY() + 1, guard.getZ(), 32, .45, .8, .45, .06);
					remaining--;
					summoned++;
				}
				break;
			}
		}
		begin(RECOVER, target);
	}

	private void pull(ServerLevel level, LivingEntity target) {
		Vec3 from = boss.position().add(0, boss.getBbHeight() * .6, 0);
		Vec3 to = boss.aim().add(0, target.getBbHeight() * .5, 0);
		for (int i = 0; i <= 16; i++) {
			Vec3 p = from.lerp(to, i / 16.0);
			level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, .05, .05, .05, 0);
		}
		boss.playSound(SoundEvents.ANVIL_LAND, .6f, .6f);
		if (!target.position().closerThan(boss.aim(), CHAIN_RADIUS, 2) || !boss.hasLineOfSight(target)
				|| target.isBlocking() && target.getLookAngle().dot(from.subtract(target.position())) > 0) {
			begin(STAGGER, target);
			return;
		}
		Vec3 pull = from.subtract(target.getBoundingBox().getCenter()).normalize().scale(1.4);
		target.setDeltaMovement(pull.x, Math.clamp(pull.y, .35, .45), pull.z);
		target.syncVelocity = true;
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), boss);
		FrostEffects.freeze(target, boss, 40, 20);
		begin(RECOVER, target);
	}

	private void rush(ServerLevel level, LivingEntity target, int tick) {
		Vec3 direction = boss.aim().subtract(boss.origin()).horizontal().normalize();
		if (tick > 0 && boss.horizontalCollision) {
			boss.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.5f, .6f);
			level.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 1, boss.getZ(), 20, .5, .5, .5, .06);
			begin(STAGGER, target);
			return;
		}
		if (tick == 0) boss.playSound(SoundEvents.RAVAGER_ROAR, 1.3f, 1.25f);
		for (var victim : opponents(level, boss.position(), RUSH_RADIUS, 2)) {
			if (victim.position().closerThan(boss.position(), RUSH_RADIUS, 2) && struck.add(victim.getId())) {
				hit(level, victim, 10, direction, .8);
			}
		}
		AABB footing = boss.getBoundingBox().move(direction.scale(RUSH_SPEED)).move(0, -2, 0);
		if (tick >= RUSH_TICKS || level.noCollision(boss, footing)) {
			followUp(CHARGE, target);
			return;
		}
		boss.setDeltaMovement(direction.scale(RUSH_SPEED).add(0, boss.getDeltaMovement().y, 0));
	}

	private void wave(ServerLevel level, LivingEntity target, int tick) {
		if (tick == 0) boss.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.4f, .7f);
		Vec3 origin = boss.origin();
		double radius = waveRadius(tick);
		for (var victim : opponents(level, origin, radius + .6, 2)) {
			Vec3 offset = victim.position().subtract(origin);
			if (victim.onGround() && Math.abs(offset.y) <= 2 && Math.abs(offset.horizontalDistance() - radius) <= .6
					&& struck.add(victim.getId())) {
				hit(level, victim, 8, offset.horizontal().normalize(), .5);
			}
		}
		if (tick >= WAVE_TICKS) followUp(QUAKE, target);
	}

	private void coal(ServerLevel level, LivingEntity target) {
		for (Vec3 mark : coalMarks(boss.aim(), boss.isRex() || boss.phase() > 0)) {
			level.sendParticles(ParticleTypes.LAVA, mark.x, mark.y + .3, mark.z, 12, .6, .2, .6, 0);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, mark.x, mark.y + .5, mark.z, 14, .65, .3, .65, .04);
			for (var victim : opponents(level, mark, COAL_RADIUS, 3)) {
				if (victim.position().closerThan(mark, COAL_RADIUS, 3) && struck.add(victim.getId())) {
					hit(level, victim, 8, victim.position().subtract(mark).horizontal().normalize(), .3);
				}
			}
		}
		level.playSound(null, boss.aim().x, boss.aim().y, boss.aim().z, SoundEvents.GENERIC_EXPLODE.value(),
				boss.getSoundSource(), 1, 1.2f);
		followUp(COAL, target);
	}

	private void hellfire(ServerLevel level, LivingEntity target) {
		Vec3 mark = boss.aim();
		for (int i = -CROSS_LENGTH; i <= CROSS_LENGTH; i++) {
			level.sendParticles(ParticleTypes.FLAME, mark.x + i, mark.y + .4, mark.z, 6, .2, .4, .5, .08);
			level.sendParticles(ParticleTypes.FLAME, mark.x, mark.y + .4, mark.z + i, 6, .5, .4, .2, .08);
		}
		boss.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .8f);
		for (var victim : opponents(level, mark, CROSS_LENGTH, 3)) {
			Vec3 offset = victim.position().subtract(mark);
			double x = Math.abs(offset.x), z = Math.abs(offset.z);
			if (Math.abs(offset.y) <= 3 && Math.max(x, z) <= CROSS_LENGTH && Math.min(x, z) <= CROSS_WIDTH) {
				hit(level, victim, 11, offset.horizontal().normalize(), .35);
			}
		}
		followUp(HELLFIRE, target);
	}

	private void crown(ServerLevel level, LivingEntity target) {
		boss.playSound(ModSounds.KRAMPUS_TOLL, 2, 1.4f);
		for (var victim : opponents(level, boss.origin(), ARENA_RADIUS, 4)) {
			Vec3 offset = victim.position().subtract(boss.origin());
			double distance = offset.horizontalDistance();
			if (Math.abs(offset.y) <= 4 && distance <= ARENA_RADIUS && (distance < CROWN_INNER || distance > CROWN_OUTER)) {
				hit(level, victim, 12, offset.horizontal().normalize(), .8);
			}
		}
		begin(RECOVER, target);
	}

	private void toll(ServerLevel level, LivingEntity target) {
		KrampusMove move = boss.move();
		boss.playSound(ModSounds.KRAMPUS_TOLL, 1.8f, move == TOLL_IN ? 1.25f : .9f);
		for (var victim : opponents(level, boss.origin(), ARENA_RADIUS, 4)) {
			Vec3 offset = victim.position().subtract(boss.origin());
			double distance = offset.horizontalDistance();
			if (distance > ARENA_RADIUS || Math.abs(offset.y) > 4) continue;
			if (move == RITUAL || (distance <= BELL_RADIUS) == (move == TOLL_OUT)) {
				hit(level, victim, move == RITUAL ? 13 : 7, offset.horizontal().normalize(), move == RITUAL ? .8 : 0);
			}
		}
		followUp(move == TOLL_OUT ? TOLL_IN : TOLL_OUT, target);
	}

	// Area attacks threaten the whole party, while leaving pets, mounts and bystanders alone.
	private Iterable<LivingEntity> opponents(ServerLevel level, Vec3 center, double radius, double height) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, radius * 2, height * 2, radius * 2),
				victim -> (victim == boss.getTarget() || victim instanceof Player) && hostile(victim)
						&& !struck.contains(victim.getId()) && boss.hasLineOfSight(victim));
	}

	private void hit(ServerLevel level, LivingEntity victim, float damage, Vec3 direction, double push) {
		if (boss.isRex()) damage *= 1.75f + .25f * boss.phase();
		if (!victim.hurtServer(level, level.damageSources().mobAttack(boss), damage)) return;
		if (boss.move() == QUAKE) FrostEffects.freeze(victim, boss, 5 * 20, 60);
		if (push > 0) {
			victim.push(direction.x * push, .22, direction.z * push);
			victim.syncVelocity = true;
		}
	}
}
