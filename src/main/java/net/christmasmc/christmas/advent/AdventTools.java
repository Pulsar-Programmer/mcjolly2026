package net.christmasmc.christmas.advent;

import java.util.List;
import java.util.Optional;

import net.christmasmc.christmas.FrostEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AdventTools {
	private AdventTools() {}

	public static class IcicleBow extends BowItem {
		public IcicleBow(Properties properties) { super(properties); }

		@Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
			super.onUseTick(level, user, stack, remaining);
			// The remaining duration is decremented after this callback.
			if (level instanceof ServerLevel && getUseDuration(stack, user) - remaining + 1 == MAX_DRAW_DURATION) {
				level.playSound(null, user.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .6f, 1.5f);
			}
		}

		@Override protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity,
				float inaccuracy, float angle, LivingEntity target) {
			projectile.addTag("christmas.icicle");
			super.shootProjectile(shooter, projectile, index, velocity, inaccuracy, angle, target);
		}
	}

	public static final class FrostbitePotion extends SplashPotionItem {
		private static final double RADIUS = 6;
		private static final int DURATION = 20 * 20;
		private static final float IMPACT_DAMAGE = 8;

		public FrostbitePotion(Properties properties) {
			super(properties.component(DataComponents.POTION_CONTENTS,
					new PotionContents(Optional.empty(), Optional.of(0x83DEFF), List.of(), Optional.empty())));
		}

		// PotionItem normally creates a water bottle and derives its name from the brew.
		@Override public ItemStack getDefaultInstance() { return new ItemStack(this); }
		@Override public Component getName(ItemStack stack) { return Component.translatable(getDescriptionId()); }

		private static void splash(ServerLevel level, Projectile projectile, Vec3 point) {
			var area = AABB.ofSize(point, RADIUS * 2, RADIUS * 2, RADIUS * 2);
			var owner = projectile.getOwner();
			for (var target : level.getEntitiesOfClass(LivingEntity.class, area,
					entity -> entity != owner && entity.isAlive() && !entity.isSpectator()
							&& entity.getBoundingBox().distanceToSqr(point) <= RADIUS * RADIUS)) {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DURATION, 3), owner);
				if (target.canFreeze()) {
					FrostEffects.freeze(target, owner, DURATION, target.getTicksRequiredToFreeze());
					target.hurtServer(level, level.damageSources().source(DamageTypes.FREEZE, projectile, owner), IMPACT_DAMAGE);
				}
			}
			level.sendParticles(ParticleTypes.SNOWFLAKE, point.x, point.y, point.z, 160, 2, .65, 2, .07);
		}
	}

	public static class Tool extends Item {
		public Tool(Properties p) { super(p); }

		@Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
			if (stack.is(AdventContent.CHAIN_GRAPPLE)) {
				Vec3 origin = player.getEyePosition();
				Vec3 aim = Entity.calculateViewVector(player.getXRot(), player.getYRot());
				BlockHitResult block = level.clip(new ClipContext(origin, origin.add(aim.scale(22)),
						ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
				Vec3 end = block.getLocation();
				EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, origin, end,
						player.getBoundingBox().expandTowards(end.subtract(origin)).inflate(1.0),
						entity -> entity instanceof LivingEntity && entity.isPickable(), origin.distanceToSqr(end));
				// Pulling other players is part of PvP, so a player the user may not harm (PvP off, same team) is skipped.
				if (hit != null && hit.getEntity() instanceof Player other && !player.canHarmPlayer(other)) hit = null;
				if ((hit == null || !(hit.getEntity() instanceof LivingEntity)) && block.getType() == HitResult.Type.MISS) {
					return InteractionResult.FAIL;
				}
				if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
				if (hit != null && hit.getEntity() instanceof LivingEntity mob) {
					Vec3 pull = player.position().subtract(mob.position()).normalize().scale(1.15);
					mob.push(pull.x, Math.max(.24, pull.y), pull.z);
					mob.syncVelocity = true;
					chill(mob, player, 100);
				} else {
					Vec3 pull = end.subtract(origin).normalize().scale(1.30);
					player.push(pull.x, Math.max(.28, pull.y), pull.z);
					player.syncVelocity = true;
				}
				GrapplePayload.broadcast(serverPlayer, hand, hit, end);
				player.getCooldowns().addCooldown(stack, 30);
				return InteractionResult.SUCCESS;
			}
			if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
			ServerLevel world = serverPlayer.level();
			int cooldown;
			if (stack.is(AdventContent.SNOWBALL_CANNON)) {
				ItemStack ammo = player.getInventory().getNonEquipmentItems().stream()
						.filter(item -> item.is(Items.PACKED_ICE) || item.is(Items.BLUE_ICE)).findFirst().orElse(ItemStack.EMPTY);
				if (ammo.isEmpty() && !player.isCreative()) return InteractionResult.FAIL;
				Item sprite = ammo.is(Items.BLUE_ICE) ? Items.BLUE_ICE : Items.PACKED_ICE;
				if (!player.isCreative()) ammo.shrink(1);
				shoot(world, player, sprite, sprite == Items.BLUE_ICE ? "blue_slug" : "slug", 2.4f, null);
				cooldown = 16;
			} else if (stack.is(AdventContent.NORTH_POLE_COMPASS)) {
				AdventWorld.pointToWorkshop(serverPlayer, stack);
				cooldown = 20;
			} else if (stack.is(AdventContent.MIRACLE_BELL)) {
				for (LivingEntity nearby : world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12),
						entity -> entity instanceof Player || entity instanceof TamableAnimal pet && pet.isTame()
								|| entity instanceof net.christmasmc.christmas.entity.ReindeerEntity deer && deer.isTamed())) {
					nearby.heal(10);
					if (nearby instanceof ServerPlayer recipient) AdventEvents.clearReputation(recipient);
				}
				world.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 1);
				world.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1, player.getZ(), 120, 2, 2, 2, .12);
				cooldown = 20 * 40;
			} else if (stack.is(AdventContent.NORTH_STAR_STAFF) || stack.is(AdventContent.STARLIGHT_BLADE)) {
				Monster target = world.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(24),
						mob -> mob.isAlive() && player.hasLineOfSight(mob)).stream()
						.min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
				if (player.isShiftKeyDown()) {
					if (AdventWorld.blizzard(world, player.blockPosition())) AdventSchedule.progress(serverPlayer, "silent_night", "calm");
					AdventWorld.calm(world);
				}
				else shoot(world, player, Items.NETHER_STAR, "starlight", 1.4f, target);
				cooldown = 35;
			} else return InteractionResult.PASS;
			player.getCooldowns().addCooldown(stack, cooldown);
			return InteractionResult.SUCCESS;
		}
	}

	public static void shoot(ServerLevel level, LivingEntity shooter, Item sprite, String type, float speed, LivingEntity target) {
		Snowball shot = new Snowball(level, shooter, new ItemStack(sprite));
		shot.addTag("christmas." + type);
		if (target != null) {
			shot.addTag("christmas.target." + target.getUUID());
			Vec3 aim = target.getBoundingBox().getCenter().subtract(shot.position());
			shot.shoot(aim.x, aim.y, aim.z, speed, 0);
		} else {
			shot.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0, speed, 0.25f);
		}
		level.addFreshEntity(shot);
	}

	private static void chill(LivingEntity target, Entity source, int ticks) {
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1), source);
		FrostEffects.freeze(target, source, ticks, ticks / 2);
	}

	public static void impact(Projectile projectile, HitResult hit) {
		if (!(projectile.level() instanceof ServerLevel level)) return;
		var tags = projectile.entityTags();
		boolean icicle = tags.contains("christmas.icicle");
		if (projectile instanceof ThrownSplashPotion potion && potion.getItem().is(AdventContent.FROSTBITE_POTION)) {
			FrostbitePotion.splash(level, projectile, hit.getLocation());
			return;
		}
		boolean starlight = tags.contains("christmas.starlight");
		boolean walnut = tags.contains("christmas.walnut");
		boolean blue = tags.contains("christmas.blue_slug");
		boolean slug = blue || tags.contains("christmas.slug");
		if (!(icicle || starlight || walnut || slug)) return;
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target) {
			boolean harmed = true;
			if (slug || starlight) {
				boolean hurt = target.hurtServer(level, level.damageSources().mobProjectile(projectile,
						projectile.getOwner() instanceof LivingEntity owner ? owner : null), blue ? 10 : starlight ? 12 : 7);
				harmed = hurt || !(target instanceof Player);
			} else if (target instanceof Player victim && projectile.getOwner() instanceof Player shooter) {
				harmed = shooter.canHarmPlayer(victim);
			}
			// Frost only follows a hit that was allowed, so it never slips past PvP being off.
			if (harmed && (icicle || slug || starlight)) chill(target, projectile.getOwner(), 110);
		}
		BlockPos center = BlockPos.containing(hit.getLocation());
		if (icicle || slug) freezeWater(level, center, 1, false);
		if (walnut) {
			for (var entity : level.getEntitiesOfClass(Monster.class, projectile.getBoundingBox().inflate(2.75),
					entity -> entity != projectile.getOwner())) {
				entity.hurtServer(level, level.damageSources().mobProjectile(projectile,
						projectile.getOwner() instanceof LivingEntity owner ? owner : null), 6);
			}
		}
		Vec3 p = hit.getLocation();
		level.sendParticles(walnut || starlight ? ParticleTypes.FIREWORK : ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 18, .25, .25, .25, .04);
	}

	public static void freezeWater(ServerLevel level, BlockPos center, int radius, boolean temporary) {
		for (var pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 0, radius))) {
			if (level.isLoaded(pos) && level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos).is(Blocks.WATER)
					&& level.getFluidState(pos).isSource() && level.getBlockState(pos.above()).isAir()) {
				level.setBlockAndUpdate(pos, (temporary ? Blocks.FROSTED_ICE : Blocks.ICE).defaultBlockState());
				if (temporary) level.scheduleTick(pos, Blocks.FROSTED_ICE, 60 + level.getRandom().nextInt(60));
			}
		}
	}
}
