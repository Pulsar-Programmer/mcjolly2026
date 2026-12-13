package net.christmasmc.christmas.entity;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModSounds;
import net.christmasmc.christmas.world.HolidayExploration;

/**
 * A cheerful little helper that turns up around snowy villages.
 * Hand it an emerald (right-click while holding one) and it gives you a festive treat back.
 */
public class ElfEntity extends PathfinderMob {
	public ElfEntity(EntityType<? extends ElfEntity> type, Level level) {
		super(type, level);
	}

	/** What one emerald buys. */
	private int tradeExperience;
	private boolean tinker;

	private ItemStack pickGift() {
		return switch (this.random.nextInt(5)) {
			case 0 -> new ItemStack(ModItems.CANDY_CANE, 4);
			case 1 -> new ItemStack(ModItems.GINGERBREAD_COOKIE, 4);
			case 2 -> new ItemStack(ModItems.HOT_COCOA, 1);
			case 3 -> new ItemStack(ModBlocks.FAIRY_LIGHTS, 4);
			default -> new ItemStack(ModBlocks.ORNAMENTS.get(random.nextInt(ModBlocks.ORNAMENTS.size())), 2);
		};
	}

	public static AttributeSupplier.Builder createElfAttributes() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 16.0)
				.add(Attributes.MOVEMENT_SPEED, 0.32)
				.add(Attributes.TEMPT_RANGE, 10.0);
	}

	/** Elves only spawn naturally inside villages, in the snowy biomes ModSpawns adds them to. */
	public static boolean checkElfSpawnRules(EntityType<ElfEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!net.christmasmc.christmas.advent.AdventSchedule.unlocked(level.getLevel(), 2)) return false;
		if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) {
			return false;
		}

		return reason != EntitySpawnReason.NATURAL || level.getLevel().isVillage(pos);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.4));
		this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, KrampusEntity.class, 12.0f, 1.0, 1.4));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(Items.EMERALD), false));
		this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0f));
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);

		if (player instanceof net.minecraft.server.level.ServerPlayer trader
				&& net.christmasmc.christmas.advent.AdventEvents.elfTrade(this, trader, held, tinker, tradeExperience)) {
			tradeExperience++;
			if (tradeExperience >= 12) net.christmasmc.christmas.advent.AdventSchedule.progress(trader, "elfs_best_friend", "level_three");
			return InteractionResult.SUCCESS;
		}
		if (!held.is(Items.EMERALD)) {
			if (player instanceof ServerPlayer serverPlayer && this.level() instanceof ServerLevel serverLevel) {
				InteractionResult result = HolidayExploration.talkToElf(serverLevel, serverPlayer, this, held);
				if (result.consumesAction()) {
					return result;
				}
			}
			return super.mobInteract(player, hand);
		}

		if (this.level() instanceof ServerLevel serverLevel) {
			held.consume(1, player);
			tradeExperience++;
			net.christmasmc.christmas.advent.AdventEvents.give(player,
					new ItemStack(net.christmasmc.christmas.advent.AdventContent.WORKSHOP_COIN));
			if (player instanceof net.minecraft.server.level.ServerPlayer trader)
				net.christmasmc.christmas.advent.AdventEvents.reputation(trader, -1);

			ItemStack gift = this.pickGift();

			if (!player.getInventory().add(gift)) {
				player.drop(gift, false, Prediction.SERVER_ONLY);
			}

			serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
			this.playSound(ModSounds.JINGLE, 1.0f, 1.0f);
		}

		return InteractionResult.SUCCESS;
	}

	public void setTinker(boolean value) { tinker = value; }

	@Override protected net.minecraft.network.chat.Component getTypeName() {
		if (getType() == net.christmasmc.christmas.registry.ModEntities.ELF) {
			return net.minecraft.network.chat.Component.translatable(tinker
					? "entity.xmasjolly26.tinker_elf" : "entity.xmasjolly26.baker_elf");
		}
		return super.getTypeName();
	}

	@Override
	public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
			net.minecraft.world.DifficultyInstance difficulty, EntitySpawnReason reason, net.minecraft.world.entity.SpawnGroupData data) {
		tinker = random.nextBoolean();
		return super.finalizeSpawn(level, difficulty, reason, data);
	}

	@Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput data) {
		super.addAdditionalSaveData(data);
		data.putInt("advent_trade_xp", tradeExperience);
		data.putBoolean("advent_tinker", tinker);
	}
	@Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput data) {
		super.readAdditionalSaveData(data);
		tradeExperience = data.getIntOr("advent_trade_xp", 0);
		tinker = data.getBooleanOr("advent_tinker", false);
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	public float getVoicePitch() {
		return 1.6f + (this.random.nextFloat() - 0.5f) * 0.2f;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.VILLAGER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.VILLAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VILLAGER_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		SoundEvents.SNOW.stepSound().ifPresent(sound -> this.playSound(sound, 0.15f, 1.4f));
	}

}
