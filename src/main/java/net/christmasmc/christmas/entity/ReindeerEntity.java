package net.christmasmc.christmas.entity;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModSounds;
import net.christmasmc.christmas.world.HolidayExploration;

/**
 * A reindeer. Feed an untamed one carrots to tame it (golden carrots always work, plain carrots
 * work about one time in three). Once tamed it rides like a horse: put a saddle on it to steer.
 * Golden carrots also breed tamed reindeer. Drops antlers, which are used to craft the sleigh.
 */
public class ReindeerEntity extends AbstractHorse {
	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> RED_NOSE =
			net.minecraft.network.syncher.SynchedEntityData.defineId(ReindeerEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
	private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> HITCHED_SLEIGH_ID =
			net.minecraft.network.syncher.SynchedEntityData.defineId(ReindeerEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
	private static final double STARLIGHT_SPEED = .10;
	private static final double STARLIGHT_JUMP = .24;
	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> STARLIGHT_FED =
			net.minecraft.network.syncher.SynchedEntityData.defineId(ReindeerEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

	@Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(RED_NOSE, false);
		data.define(STARLIGHT_FED, false);
		data.define(HITCHED_SLEIGH_ID, -1);
	}

	public boolean isStarlightFed() { return entityData.get(STARLIGHT_FED); }
	public boolean isRedNosed() { return entityData.get(RED_NOSE); }
	void setRedNosed(boolean redNosed) { entityData.set(RED_NOSE, redNosed); }
	public void setHitchedSleighId(int sleighId) { entityData.set(HITCHED_SLEIGH_ID, sleighId); }
	public boolean isHitchedToSleigh() { return entityData.get(HITCHED_SLEIGH_ID) != -1; }

	@Override public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
			net.minecraft.world.DifficultyInstance difficulty, EntitySpawnReason reason, net.minecraft.world.entity.SpawnGroupData data) {
		entityData.set(RED_NOSE, random.nextInt(12) == 0);
		return super.finalizeSpawn(level, difficulty, reason, data);
	}

	@Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput data) {
		super.addAdditionalSaveData(data);
		data.putBoolean("advent_red_nose", isRedNosed());
		data.putBoolean("advent_starlight_fed", isStarlightFed());
		if (isStarlightFed()) data.putInt("advent_starlight_version", 2);
	}
	@Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput data) {
		super.readAdditionalSaveData(data);
		entityData.set(RED_NOSE, data.getBooleanOr("advent_red_nose", false));
		entityData.set(STARLIGHT_FED, data.getBooleanOr("advent_starlight_fed", false));
		if (isStarlightFed() && data.getIntOr("advent_starlight_version", 1) < 2) {
			// Older saves already include the original bonuses in the base attributes.
			addStarlightBonuses(STARLIGHT_SPEED - .035, STARLIGHT_JUMP - .12);
		}
	}

	private void addStarlightBonuses(double speed, double jump) {
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getAttributeBaseValue(Attributes.MOVEMENT_SPEED) + speed);
		getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(getAttributeBaseValue(Attributes.JUMP_STRENGTH) + jump);
	}

	/** Santa's own team can't be hurt; only commands that bypass invulnerability remove them early. */
	@Override public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return entityTags().contains(SleighEntity.SANTA_TEAM)
				&& !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| super.isInvulnerableTo(level, source);
	}

	@Nullable SleighEntity hitchedSleigh() {
		if (!isHitchedToSleigh() || !isAlive() || isVehicle()) return null;
		return level().getEntity(entityData.get(HITCHED_SLEIGH_ID)) instanceof SleighEntity sleigh && sleigh.isAlive()
				? sleigh : null;
	}

	@Override public void calculateEntityAnimation(boolean includeVertical) {
		// While hitched, only advance the vanilla gait after the sleigh has moved us.
		if (hitchedSleigh() == null) super.calculateEntityAnimation(includeVertical);
	}

	void followSleigh(Vec3 target, float yaw) {
		getInterpolation().cancel();
		setDeltaMovement(Vec3.ZERO);
		setPos(target);
		setYRot(yaw);
		setYHeadRot(yaw);
		setYBodyRot(yaw);
		setXRot(0);
		super.calculateEntityAnimation(false);
	}

	@Override public void tick() {
		if (level().isClientSide() && hitchedSleigh() != null) {
			getInterpolation().cancel();
			setDeltaMovement(Vec3.ZERO);
		}
		double x = getX();
		double z = getZ();
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		if (this.tickCount % 24 == 0) {
			boolean walking = Math.abs(this.getX() - x) + Math.abs(this.getZ() - z) > 0.04;
			if (this.isStranded() || (walking && this.getItemBySlot(EquipmentSlot.BODY).is(ModItems.SLEIGH_BELL))) {
				this.playSound(ModSounds.JINGLE, 0.45f, 1.12f);
			}
			if (this.isStranded() && walking && this.onGround()) {
				level.sendParticles(ParticleTypes.SNOWFLAKE, x, this.getY() + 0.1, z, 4, 0.16, 0.02, 0.16, 0.0);
			}
		}
		var hitched = getAttached(SleighEntity.HITCHED_TO);
		if (hitched != null) {
			getNavigation().stop();
			if (level.getEntity(hitched) instanceof SleighEntity sleigh && sleigh.isAlive()) {
				setHitchedSleighId(sleigh.getId());
			} else {
				removeAttached(SleighEntity.HITCHED_TO);
				setHitchedSleighId(-1);
			}
		} else if (isHitchedToSleigh()) {
			setHitchedSleighId(-1);
		}
		if (!isRedNosed() || tickCount % 20 != 0) return;
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 2, .2, .15, .2, .015);
		if (getControllingPassenger() instanceof net.minecraft.server.level.ServerPlayer rider) {
			rider.removeEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
			rider.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION,
					240, 0, true, false));
		}
	}
	public ReindeerEntity(EntityType<? extends AbstractHorse> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createReindeerAttributes() {
		return AbstractHorse.createBaseHorseAttributes()
				.add(Attributes.MAX_HEALTH, 24.0)
				.add(Attributes.MOVEMENT_SPEED, 0.26)
				.add(Attributes.JUMP_STRENGTH, 0.75)
				.add(Attributes.TEMPT_RANGE, 10.0);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(2, new TemptGoal(this, 1.05, Ingredient.of(Items.CARROT, Items.GOLDEN_CARROT), false) {
			@Override
			public boolean canUse() {
				return !ReindeerEntity.this.isVehicle() && ReindeerEntity.this.isStranded() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !ReindeerEntity.this.isVehicle() && ReindeerEntity.this.isStranded() && super.canContinueToUse();
			}
		});
	}

	private boolean isStranded() {
		return this.entityTags().contains(HolidayExploration.STRANDED_REINDEER);
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT)
				|| stack.is(net.christmasmc.christmas.advent.AdventContent.STARLIGHT_CARROT);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.is(net.christmasmc.christmas.advent.AdventContent.REINDEER_HARNESS) && isTamed()
				&& getOwner() == player) {
			if (level() instanceof ServerLevel serverLevel) {
				held.set(net.christmasmc.christmas.advent.AdventStorage.HARNESS_TARGET, getUUID());
				serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
						getX(), getY() + 1.1, getZ(), 8, .35, .3, .35, 0);
				if (player instanceof net.minecraft.server.level.ServerPlayer owner)
					owner.sendSystemMessage(net.minecraft.network.chat.Component.literal("Reindeer selected. Use the harness on your sleigh."), true);
			}
			return InteractionResult.SUCCESS;
		}
		boolean starlight = held.is(net.christmasmc.christmas.advent.AdventContent.STARLIGHT_CARROT);
		if (starlight && isTamed() && !isStarlightFed()) {
			if (!(level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
			entityData.set(STARLIGHT_FED, true);
			addStarlightBonuses(STARLIGHT_SPEED, STARLIGHT_JUMP);
			server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
					getX(), getY() + 1, getZ(), 16, .4, .4, .4, .05);
			playSound(SoundEvents.HORSE_EAT, 1, 1.2f);
			if (player instanceof net.minecraft.server.level.ServerPlayer feeder) {
				feeder.sendSystemMessage(net.minecraft.network.chat.Component.literal(
						"Faster running, higher jumps and +25% sleigh speed when hitched!"), true);
				net.christmasmc.christmas.advent.AdventSchedule.progress(feeder, "starlight_snack", "feed");
			}
			held.consume(1, player);
			if (!isBaby() && canFallInLove()) setInLove(player);
			return InteractionResult.SUCCESS;
		}

		ItemStack equipped = this.getItemBySlot(EquipmentSlot.BODY);
		boolean equip = held.is(ModItems.SLEIGH_BELL) || held.is(ModItems.FESTIVE_HARNESS);
		boolean remove = held.isEmpty() && player.isShiftKeyDown()
				&& (equipped.is(ModItems.SLEIGH_BELL) || equipped.is(ModItems.FESTIVE_HARNESS));
		if (this.isTamed() && !this.isVehicle() && this.getOwnerReference() != null
				&& this.getOwnerReference().getUUID().equals(player.getUUID())
				&& (equip || remove)) {
			if (!this.level().isClientSide()) {
				ItemStack accessory = equip ? held.copyWithCount(1) : ItemStack.EMPTY;
				if (equip) {
					if (player instanceof net.minecraft.server.level.ServerPlayer dresser)
						net.christmasmc.christmas.advent.AdventSchedule.progress(dresser, "jingle_all_the_way", "dress");
					held.consume(1, player);
					this.setGuaranteedDrop(EquipmentSlot.BODY);
				}
				this.setItemSlot(EquipmentSlot.BODY, accessory);
				if (!equipped.isEmpty() && !player.getInventory().add(equipped)) {
					player.drop(equipped, false, Prediction.SERVER_ONLY);
				}
				this.playSound(ModSounds.JINGLE, 0.65f, 1.15f);
			}
			return InteractionResult.SUCCESS;
		}

		if (!this.isFood(held) || this.isVehicle()) {
			return super.mobInteract(player, hand);
		}

		if (!this.isTamed()) {
			if (!this.level().isClientSide()) {
				boolean golden = (held.is(Items.GOLDEN_CARROT) || starlight);
				held.consume(1, player);
				this.playSound(SoundEvents.HORSE_EAT, 1.0f, 0.8f);

				if (golden || this.random.nextInt(3) == 0) {
					this.tameWithName(player); // also shows the hearts
				} else {
					this.level().broadcastEntityEvent(this, (byte) 6); // smoke
				}
			}

			return InteractionResult.SUCCESS;
		}

		// Tamed: carrots heal, golden carrots also start breeding.
		boolean used = false;

		if (this.getHealth() < this.getMaxHealth()) {
			this.heal((held.is(Items.GOLDEN_CARROT) || starlight) ? 6.0f : 2.0f);
			used = true;
		}

		if ((held.is(Items.GOLDEN_CARROT) || starlight) && !this.isBaby() && this.canFallInLove()) {
			this.setInLove(player);
			used = true;
		}

		if (!used) {
			return super.mobInteract(player, hand);
		}

		if (!this.level().isClientSide()) {
			held.consume(1, player);
			this.playSound(SoundEvents.HORSE_EAT, 1.0f, 0.8f);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		ReindeerEntity calf = ModEntities.REINDEER.create(level, EntitySpawnReason.BREEDING);

		if (calf != null) {
			calf.setTamed(true);
			calf.setOwner(getOwner());
			calf.entityData.set(RED_NOSE, random.nextInt(isRedNosed() ? 6 : 12) == 0);
			if (calf.isRedNosed() && getLoveCause() != null)
				net.christmasmc.christmas.advent.AdventSchedule.progress(getLoveCause(), "rudolphs_lineage", "discover");
		}

		return calf;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.HORSE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.HORSE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.HORSE_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.7f + (this.random.nextFloat() - 0.5f) * 0.1f;
	}

	@Override
	public boolean canFreeze() {
		return false;
	}
}
