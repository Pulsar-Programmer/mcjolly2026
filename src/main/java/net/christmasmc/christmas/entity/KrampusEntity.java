package net.christmasmc.christmas.entity;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** The snowy biome hunter and its Christmas Day variant share a combat controller. */
public class KrampusEntity extends Monster {
	/** One natural spawn attempt in this many that pass the monster checks actually spawns Krampus. */
	private static final int SPAWN_RARITY = 6;
	private static final KrampusMove[] MOVES = KrampusMove.values();
	private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockPos> ANCHOR = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Vector3fc> AIM = SynchedEntityData.defineId(KrampusEntity.class, EntityDataSerializers.VECTOR3);

	private final ServerBossEvent bossEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), getName(),
			BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
	private final KrampusCombat combat = new KrampusCombat(this, bossEvent);

	public KrampusEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 60;
		combat.updateBar();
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
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
			@Override public boolean canUse() { return move() == KrampusMove.IDLE && super.canUse(); }
			@Override public boolean canContinueToUse() { return move() == KrampusMove.IDLE && super.canContinueToUse(); }
			@Override public void tick() {
				if (move() == KrampusMove.IDLE) super.tick();
			}
		});
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0f));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(MOVE, KrampusMove.IDLE.ordinal());
		data.define(START, 0L);
		data.define(PHASE, 0);
		data.define(ANCHOR, BlockPos.ZERO);
		data.define(ORIGIN, new Vector3f());
		data.define(AIM, new Vector3f());
	}

	public boolean isRex() { return getType() == AdventEntities.REX; }
	public int phase() { return entityData.get(PHASE); }
	void setPhase(int phase) { entityData.set(PHASE, phase); }
	public KrampusMove move() { return MOVES[entityData.get(MOVE)]; }
	public int moveAge() {
		return move() == KrampusMove.IDLE ? 0 : (int) Math.max(0, level().getGameTime() - entityData.get(START));
	}
	public Vec3 origin() { return Vec3.atLowerCornerOf(entityData.get(ANCHOR)).add(new Vec3(entityData.get(ORIGIN))); }
	public Vec3 aim() { return Vec3.atLowerCornerOf(entityData.get(ANCHOR)).add(new Vec3(entityData.get(AIM))); }

	void beginMove(KrampusMove move, Vec3 aim) {
		// Offsets from a block keep sub-block precision even near the world border.
		Vec3 anchor = Vec3.atLowerCornerOf(blockPosition());
		entityData.set(ANCHOR, blockPosition());
		entityData.set(ORIGIN, position().subtract(anchor).toVector3f());
		entityData.set(AIM, aim.subtract(anchor).toVector3f());
		entityData.set(START, level().getGameTime());
		entityData.set(MOVE, move.ordinal());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bossEvent.setProgress(getHealth() / getMaxHealth());
		combat.tick(level);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() && isAlive()) KrampusEffects.tick(this);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput data) {
		super.addAdditionalSaveData(data);
		data.putInt("krampus_phase", phase());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput data) {
		super.readAdditionalSaveData(data);
		// Remember completed transitions, but never resume a half-telegraphed hit on load.
		setPhase(Math.clamp(data.getIntOr("krampus_phase", 0), 0, isRex() ? 2 : 1));
		combat.updateBar();
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 1.5, getZ(), 48, .6, .9, .6, .12);
			playSound(ModSounds.KRAMPUS_FALL, 1.6f, isRex() ? .85f : 1);
		}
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
