package net.christmasmc.christmas.entity;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * Krampus: a rare boss that stalks snowy biomes at night. It has a boss bar, hits hard,
 * chills and slows whatever it strikes (see ModEvents), and every few seconds lashes out
 * with its chains to drag a distant target toward it. Drops Krampus chains for the frost sword.
 */
public class KrampusEntity extends Monster {
	/** One natural spawn attempt in this many that pass the monster checks actually spawns Krampus. */
	private static final int SPAWN_RARITY = 6;
	private static final int CHAIN_PULL_COOLDOWN = 8 * 20;

	private final ServerBossEvent bossEvent = new ServerBossEvent(
			Mth.createInsecureUUID(this.random),
			Component.translatable("entity.christmas.krampus"),
			BossEvent.BossBarColor.RED,
			BossEvent.BossBarOverlay.NOTCHED_10);

	private int chainPullCooldown = CHAIN_PULL_COOLDOWN;

	public KrampusEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 60;
	}

	public static AttributeSupplier.Builder createKrampusAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 200.0)
				.add(Attributes.ATTACK_DAMAGE, 11.0)
				.add(Attributes.ATTACK_KNOCKBACK, 1.0)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FOLLOW_RANGE, 40.0);
	}

	public static boolean checkKrampusSpawnRules(EntityType<KrampusEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!net.christmasmc.christmas.advent.AdventSchedule.unlocked(level.getLevel(), 10)) return false;
		if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
			return false;
		}

		return reason != EntitySpawnReason.NATURAL || random.nextInt(SPAWN_RARITY) == 0;
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0f));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

		if (this.chainPullCooldown > 0) {
			this.chainPullCooldown--;
			return;
		}

		LivingEntity target = this.getTarget();

		if (target == null || !target.isAlive()) {
			return;
		}

		double distance = this.distanceTo(target);

		if (distance > 4.0 && distance < 16.0 && this.hasLineOfSight(target)) {
			pullWithChains(level, target);
			this.chainPullCooldown = CHAIN_PULL_COOLDOWN;
		}
	}

	/** Yanks the target toward Krampus and slows it, with a trail of particles along the chain. */
	private void pullWithChains(ServerLevel level, LivingEntity target) {
		Vec3 from = target.position().add(0, target.getBbHeight() * 0.5, 0);
		Vec3 to = this.position().add(0, this.getBbHeight() * 0.6, 0);
		Vec3 pull = to.subtract(from).normalize().scale(1.4);

		target.setDeltaMovement(pull.x, Math.clamp(pull.y, 0.35, 0.45), pull.z);
		target.syncVelocity = true; // send the new velocity to the client (players move client-side)
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 2 * 20, 1), this);

		for (int i = 0; i <= 10; i++) {
			Vec3 p = from.lerp(to, i / 10.0);
			level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
		}

		this.playSound(SoundEvents.ANVIL_LAND, 0.6f, 0.6f);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public boolean canFreeze() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.RAVAGER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.RAVAGER_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.6f;
	}
}
