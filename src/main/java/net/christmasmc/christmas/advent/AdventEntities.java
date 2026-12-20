package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.List;

import net.christmasmc.christmas.entity.ElfEntity;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModSounds;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class AdventEntities {
	public static final EntityType<Santa> SANTA = ModEntities.register("santa",
			FabricEntityType.Builder.createMob(Santa::new, MobCategory.MISC, mob -> mob
					.defaultAttributes(() -> ElfEntity.createElfAttributes().add(Attributes.MAX_HEALTH, 400)))
					.sized(.98f, 2.55f).eyeHeight(1.94f).clientTrackingRange(12));
	public static final EntityType<Helper> NUTCRACKER = ModEntities.register("nutcracker_sentinel",
			FabricEntityType.Builder.createMob(Helper::new, MobCategory.MISC, mob -> mob
					.defaultAttributes(() -> ElfEntity.createElfAttributes().add(Attributes.MAX_HEALTH, 32)))
					.sized(.65f, 1.55f).eyeHeight(1.3f).clientTrackingRange(10));
	public static final EntityType<Helper> GINGERBREAD_GOLEM = ModEntities.register("gingerbread_golem",
			FabricEntityType.Builder.createMob(Helper::new, MobCategory.MISC, mob -> mob
					.defaultAttributes(() -> ElfEntity.createElfAttributes().add(Attributes.MOVEMENT_SPEED, .38)))
					.sized(.38f, .68f).eyeHeight(.58f).clientTrackingRange(10));
	public static final EntityType<KrampusRex> REX = ModEntities.register("krampus_rex",
			FabricEntityType.Builder.createMob(KrampusRex::new, MobCategory.MONSTER, mob -> mob
					.defaultAttributes(() -> KrampusEntity.createKrampusAttributes().add(Attributes.MAX_HEALTH, 350)
							.add(Attributes.ATTACK_DAMAGE, 20)))
					.sized(1.2f, 3.0f).eyeHeight(2.7f).clientTrackingRange(14).fireImmune().notInPeaceful());

	private AdventEntities() {}
	public static void initialize() {}

	public static final class Santa extends ElfEntity {
		private static final byte LAUGH = 80;
		public static final int LAUGH_TICKS = 35;
		public static final int FLYBY_TICKS = 240;
		private static final int GIFT_INTERVAL = 40;
		private static final int GREET_COOLDOWN = 2400;
		private static final int NAUGHTY_COOLDOWN = 600;
		/** Santa's call to his team, from "A Visit from St. Nicholas", keyed by the flight tick it is spoken on. */
		private static final java.util.Map<Integer, String> ROLL_CALL = java.util.Map.of(
				FLYBY_TICKS, "Now, Dasher! now, Dancer! now, Prancer and Vixen!",
				FLYBY_TICKS - 30, "On, Comet! on, Cupid! on, Donner and Blitzen!",
				FLYBY_TICKS - 60, "Light the way, Rudolph!",
				0, "Happy Christmas to all, and to all a good night!");
		private static final List<String> GREETINGS = List.of(
				"Ho ho ho! Merry Christmas, %s!",
				"Why, if it isn't %s! You're on my nice list this year.",
				"%s! Rudolph sends his regards.",
				"Mind the cookies, %s. Mrs. Claus counts them.",
				"Have you been good this year, %s? I have a feeling you have.",
				"The elves have been asking about you, %s!");
		private int airborneTicks;
		private int laughCooldown;
		private int laughTicks;
		private int readers;
		private int naughtyCooldown;
		private final java.util.Map<java.util.UUID, Integer> greeted = new java.util.HashMap<>();

		void reading(boolean start) { readers += start ? 1 : -1; }

		@Override public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
			return source.is(DamageTypeTags.IS_FALL) || super.isInvulnerableTo(level, source);
		}

		/** Hitting Santa earns a lump of coal: he still feels it, but he remembers. */
		@Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
			boolean hurt = super.hurtServer(level, source, amount);
			if (hurt && naughtyCooldown == 0 && source.getEntity() instanceof ServerPlayer naughty && !naughty.isCreative()) {
				naughtyCooldown = NAUGHTY_COOLDOWN;
				say(naughty, "Ho ho... no! That's the naughty list for you, " + naughty.getName().getString() + ".");
				AdventEvents.give(naughty, new ItemStack(AdventContent.CURSED_COAL));
				level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.6, getZ(), 12, .3, .3, .3, .02);
			}
			return hurt;
		}

		@Override protected void customServerAiStep(ServerLevel level) {
			super.customServerAiStep(level);
			if (readers > 0) getNavigation().stop();
		}

		@Override public float getVoicePitch() { return .98f + random.nextFloat() * .04f; }
		@Override protected SoundEvent getAmbientSound() { return ModSounds.SANTA_LAUGH; }
		@Override public int getAmbientSoundInterval() { return 500; }
		@Override public void playAmbientSound() { laugh(1); }

		void laugh(float volume) {
			if (laughCooldown > 0 || isSilent()) return;
			laughCooldown = 100;
			ambientSoundTime = -getAmbientSoundInterval();
			playSound(getAmbientSound(), volume * .85f, getVoicePitch());
			level().broadcastEntityEvent(this, LAUGH);
		}

		@Override public void handleEntityEvent(byte event) {
			if (event == LAUGH) laughTicks = LAUGH_TICKS;
			else super.handleEntityEvent(event);
		}

		public int laughTicks() { return laughTicks; }
		public boolean isFlying() { return airborneTicks > 0; }

		public Santa(EntityType<? extends ElfEntity> type, Level level) { super(type, level); }
		public void startFlyby() {
			this.airborneTicks = FLYBY_TICKS;
			laugh(2);
			if (level() instanceof ServerLevel world) callTeam(world);
		}

		@Override public void tick() {
			super.tick();
			if (laughTicks > 0) laughTicks--;
			if (laughCooldown > 0) laughCooldown--;
			if (naughtyCooldown > 0) naughtyCooldown--;
			if (!(level() instanceof ServerLevel world)) return;
			if (airborneTicks <= 0) {
				if (!isPassenger()) visitNeighbours(world);
				return;
			}
			if (!(getVehicle() instanceof net.christmasmc.christmas.entity.SleighEntity sleigh)) {
				// A flyby Santa who lost his sleigh heads home rather than staying in the world for good.
				leaveFlyby(world);
				return;
			}
			airborneTicks--;
			sleigh.setDeltaMovement(.28, airborneTicks > 30 ? -.035 : -.30, 0);
			sleigh.syncVelocity = true;
			world.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 3, .5, .2, .5, .04);
			if (airborneTicks % 20 == 0) playSound(ModSounds.JINGLE, 1.6f, .9f + random.nextFloat() * .2f);
			callTeam(world);
			if (airborneTicks % GIFT_INTERVAL == 0) dropPresent(world);
			if (airborneTicks == 0) {
				// The flight is over: Santa, his sleigh and his team all leave, so flybys never pile up.
				sleigh.discard();
				leaveFlyby(world);
			}
		}

		private void leaveFlyby(ServerLevel world) {
			airborneTicks = 0;
			world.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 30, .6, .8, .6, .06);
			discard();
		}

		/** Calls out to his reindeer, so everyone under the flight path hears the roll call. */
		private void callTeam(ServerLevel world) {
			String line = ROLL_CALL.get(airborneTicks);
			if (line == null) return;
			for (var listener : world.getPlayers(player -> player.distanceToSqr(this) < 96 * 96)) say(listener, line);
		}

		private void say(ServerPlayer listener, String line) {
			listener.sendSystemMessage(net.minecraft.network.chat.Component.literal("Santa: ").withStyle(net.minecraft.ChatFormatting.RED)
					.append(net.minecraft.network.chat.Component.literal(line).withStyle(net.minecraft.ChatFormatting.GOLD,
							net.minecraft.ChatFormatting.ITALIC)));
		}

		/** Drops a Golden Present, tossed toward the nearest player below the sleigh when there is one. */
		private void dropPresent(ServerLevel world) {
			var gift = spawnAtLocation(world, AdventStorage.rarePresent(world));
			if (gift == null) return;
			gift.setNoGravity(true);
			gift.addTag("christmas.airdrop");
			var target = world.getNearestPlayer(getX(), getY(), getZ(), 40, player -> !player.isSpectator() && player.getY() < getY());
			double vx = 0, vz = 0;
			if (target != null) {
				// The present falls about .25 blocks a tick and loses 2% of its sideways speed every tick.
				double fall = Math.max(4, (getY() - target.getY()) / .25);
				double carry = (1 - Math.pow(.98, fall)) / .02;
				vx = Math.clamp((target.getX() - getX()) / carry, -1, 1);
				vz = Math.clamp((target.getZ() - getZ()) / carry, -1, 1);
			}
			gift.setDeltaMovement(vx, -.16, vz);
			world.sendParticles(ParticleTypes.FIREWORK, gift.getX(), gift.getY(), gift.getZ(), 8, .2, .2, .2, .05);
		}

		/** On the ground Santa greets visitors, shares treats and cheer, and rings away monsters. */
		private void visitNeighbours(ServerLevel world) {
			if (tickCount % 20 == 0) {
				for (var visitor : world.getPlayers(player -> !player.isSpectator() && player.distanceToSqr(this) < 36)) {
					Integer last = greeted.get(visitor.getUUID());
					if (last != null && tickCount - last < GREET_COOLDOWN) continue;
					greeted.put(visitor.getUUID(), tickCount);
					getLookControl().setLookAt(visitor);
					laugh(1);
					say(visitor, GREETINGS.get(random.nextInt(GREETINGS.size())).formatted(visitor.getName().getString()));
					AdventEvents.give(visitor, new ItemStack(random.nextBoolean()
							? net.christmasmc.christmas.registry.ModItems.CANDY_CANE
							: net.christmasmc.christmas.registry.ModItems.GINGERBREAD_COOKIE));
				}
			}
			if (tickCount % 30 == 0) ringBell(world);
			if (tickCount % 200 == 0) spreadCheer(world);
		}

		private void ringBell(ServerLevel world) {
			var monsters = world.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(5), Monster::isAlive);
			if (monsters.isEmpty()) return;
			for (var mob : monsters) {
				var away = mob.position().subtract(position()).multiply(1, 0, 1);
				var push = away.lengthSqr() > 1e-4 ? away.normalize() : new net.minecraft.world.phys.Vec3(1, 0, 0);
				mob.push(push.x * 1.1, .4, push.z * 1.1);
				mob.syncVelocity = true;
				world.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY() + 1, mob.getZ(), 10, .3, .4, .3, .05);
			}
			playSound(ModSounds.JINGLE, 1.2f, 1.25f);
		}

		private void spreadCheer(ServerLevel world) {
			var area = getBoundingBox().inflate(8);
			boolean cheered = false;
			for (var player : world.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator())) {
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION,
						100, 0, true, true));
				cheered = true;
			}
			for (var friend : world.getEntitiesOfClass(LivingEntity.class, area, friend -> friend != this && friend.isAlive()
					&& (friend instanceof net.christmasmc.christmas.entity.ReindeerEntity || friend instanceof ElfEntity))) {
				if (friend.getHealth() < friend.getMaxHealth()) {
					friend.heal(4);
					world.sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY() + friend.getBbHeight(), friend.getZ(), 2, .3, .2, .3, 0);
					cheered = true;
				}
			}
			if (cheered) world.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.8, getZ(), 12, .6, .4, .6, .02);
		}

		@Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
			if (!(player instanceof ServerPlayer visitor)) return InteractionResult.SUCCESS;
			AdventSchedule.progress(visitor, "believe", "meet");
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(AdventContent.WORKSHOP_COIN)) {
				laugh(1);
				WishMenu.open(this, visitor, hand);
				return InteractionResult.SUCCESS;
			}
			if (stack.getCount() < 16) {
				visitor.sendSystemMessage(net.minecraft.network.chat.Component.literal("Bring 16 Workshop Coins or visit empty-handed to make a wish."), true);
				return InteractionResult.SUCCESS;
			}
			stack.consume(16, player);
			var relics = List.of(AdventContent.SANTA_HAT, AdventContent.SANTA_COAT, AdventContent.SANTA_PANTS,
					AdventContent.SANTA_BOOTS, AdventContent.NORTH_STAR_STAFF, AdventContent.STARLIGHT_BLADE, AdventContent.MIRACLE_BELL);
			AdventEvents.give(player, new ItemStack(relics.get(random.nextInt(relics.size()))));
			AdventEvents.give(player, AdventStorage.rarePresent((net.minecraft.server.level.ServerLevel) visitor.level()));
			celebrate(visitor.level());
			return InteractionResult.SUCCESS;
		}

		void celebrate(ServerLevel level) {
			laugh(1);
			playSound(ModSounds.JINGLE, .55f, .8f);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.8, getZ(), 25, .4, .5, .4, .03);
		}

		@Override protected void addAdditionalSaveData(ValueOutput data) {
			super.addAdditionalSaveData(data);
			data.putInt("advent_flyby_ticks", airborneTicks);
		}
		@Override protected void readAdditionalSaveData(ValueInput data) {
			super.readAdditionalSaveData(data);
			airborneTicks = data.getIntOr("advent_flyby_ticks", 0);
		}
	}

	public static final class KrampusRex extends KrampusEntity {
		public KrampusRex(EntityType<? extends Monster> type, Level level) { super(type, level); }
		@Override protected void registerGoals() {
			super.registerGoals();
			targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this, Santa.class, true));
		}
	}

	public static final class Helper extends ElfEntity {
		private BlockPos home;
		private final net.minecraft.world.SimpleContainer harvest = new net.minecraft.world.SimpleContainer(9);
		public Helper(EntityType<? extends ElfEntity> type, Level level) { super(type, level); }
		@Override protected InteractionResult mobInteract(Player player, InteractionHand hand) { return InteractionResult.PASS; }

		@Override protected void registerGoals() {
			goalSelector.addGoal(0, new FloatGoal(this));
			goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
			goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		}

		@Override protected void customServerAiStep(ServerLevel level) {
			super.customServerAiStep(level);
			if (home == null) home = blockPosition();
			if (tickCount % 30 != 0) return;
			if (home.distSqr(blockPosition()) > 144) {
				getNavigation().moveTo(home.getX() + .5, home.getY(), home.getZ() + .5, 1.1);
				return;
			}
			if (getType() == NUTCRACKER) {
				var target = level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(12),
						mob -> mob.isAlive() && hasLineOfSight(mob)).stream().findFirst().orElse(null);
				if (target != null) AdventTools.shoot(level, this, net.minecraft.world.item.Items.COCOA_BEANS, "walnut", 1.15f, target);
				else if (random.nextInt(4) == 0) getNavigation().moveTo(home.getX() + random.nextInt(9) - 4,
						home.getY(), home.getZ() + random.nextInt(9) - 4, .8);
			} else if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
				tendGarden(level);
			}
		}

		private void tendGarden(ServerLevel level) {
			Container chest = null;
			BlockPos chestPos = null;
			for (var position : BlockPos.betweenClosed(home.offset(-5, -2, -5), home.offset(5, 2, 5))) {
				if (level.getBlockState(position).is(Blocks.CHEST) && level.getBlockEntity(position) instanceof Container container) {
					chest = container;
					chestPos = position.immutable();
					break;
				}
			}
			if (chest == null) return;
			if (!harvest.isEmpty()) {
				if (chestPos.closerToCenterThan(position(), 2.5)) {
					for (int slot = 0; slot < harvest.getContainerSize(); slot++) store(chest, harvest.getItem(slot));
				} else {
					var adjacent = chestPos.relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(random));
					getNavigation().moveTo(adjacent.getX() + .5, adjacent.getY(), adjacent.getZ() + .5, 1);
				}
				return;
			}
			for (var entity : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, getBoundingBox().inflate(3))) {
				if (!entity.hasPickUpDelay()) {
					store(harvest, entity.getItem());
					if (entity.getItem().isEmpty()) entity.discard();
				}
			}
			if (!harvest.isEmpty()) return;
			for (var position : BlockPos.betweenClosed(home.offset(-4, -1, -4), home.offset(4, 1, 4))) {
				var state = level.getBlockState(position);
				boolean crop = state.getBlock() instanceof CropBlock plant && plant.isMaxAge(state);
				if (!crop && !state.is(Blocks.SNOW)) continue;
				if (!position.closerToCenterThan(position(), 2)) {
					getNavigation().moveTo(position.getX() + .5, position.getY(), position.getZ() + .5, 1);
					return;
				}
				List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, position, null, this,
						new ItemStack(net.minecraft.world.item.Items.WOODEN_SHOVEL)));
				level.setBlockAndUpdate(position, crop ? state.getBlock().defaultBlockState() : Blocks.AIR.defaultBlockState());
				for (var stack : drops) {
					store(harvest, stack);
					if (!stack.isEmpty()) Block.popResource(level, position, stack);
				}
				return;
			}
		}

		private static void store(Container chest, ItemStack stack) {
			for (int i = 0; i < chest.getContainerSize() && !stack.isEmpty(); i++) {
				var current = chest.getItem(i);
				if (current.isEmpty()) chest.setItem(i, stack.split(stack.getMaxStackSize()));
				else if (ItemStack.isSameItemSameComponents(current, stack)) {
					int count = Math.min(stack.getCount(), current.getMaxStackSize() - current.getCount());
					current.grow(count);
					stack.shrink(count);
				}
			}
			chest.setChanged();
		}

		@Override protected void addAdditionalSaveData(ValueOutput data) {
			super.addAdditionalSaveData(data);
			if (home != null) data.store("advent_home", BlockPos.CODEC, home);
			harvest.storeAsItemList(data.list("advent_harvest", ItemStack.CODEC));
		}
		@Override protected void readAdditionalSaveData(ValueInput data) {
			super.readAdditionalSaveData(data);
			home = data.read("advent_home", BlockPos.CODEC).orElse(null);
			harvest.fromItemList(data.listOrEmpty("advent_harvest", ItemStack.CODEC));
		}

		@Override protected void dropCustomDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean recentlyHit) {
			super.dropCustomDeathLoot(level, source, recentlyHit);
			for (ItemStack stack : harvest.removeAllItems()) spawnAtLocation(level, stack);
		}
	}
}
