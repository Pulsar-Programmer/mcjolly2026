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
	public void tick() {
		double x = this.getX();
		double z = this.getZ();
		super.tick();
		if (this.tickCount % 24 == 0 && this.level() instanceof ServerLevel server) {
			boolean walking = Math.abs(this.getX() - x) + Math.abs(this.getZ() - z) > 0.04;
			if (this.isStranded() || (walking && this.getItemBySlot(EquipmentSlot.BODY).is(ModItems.SLEIGH_BELL))) {
				this.playSound(ModSounds.JINGLE, 0.45f, 1.12f);
			}
			if (this.isStranded() && walking && this.onGround()) {
				server.sendParticles(ParticleTypes.SNOWFLAKE, x, this.getY() + 0.1, z, 4, 0.16, 0.02, 0.16, 0.0);
			}
		}
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);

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
				boolean golden = held.is(Items.GOLDEN_CARROT);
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
			this.heal(held.is(Items.GOLDEN_CARROT) ? 6.0f : 2.0f);
			used = true;
		}

		if (held.is(Items.GOLDEN_CARROT) && !this.isBaby() && this.canFallInLove()) {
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
