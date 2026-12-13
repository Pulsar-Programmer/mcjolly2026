package net.christmasmc.christmas.entity;

import java.util.function.Supplier;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import net.christmasmc.christmas.world.SleighCourse;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.registry.ModSounds;
import net.christmasmc.christmas.registry.ModEntities;
import net.minecraft.world.entity.EntitySpawnReason;

/** A two-seat runner sled with the boat's mounting, collision and vehicle synchronization. */
public class SleighEntity extends Boat {
	private static final String SANTA_TEAM = "christmas.santa_team";
	private static final int BUMPER = 1;
	private static final int SACK = 2;
	private static final int FLIGHT = 4;
	private static final EntityDataAccessor<Integer> UPGRADES = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TEAM_SIZE = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> STARLIGHT_COUNT = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> FIRST_DEER_ID = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SECOND_DEER_ID = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private final SimpleContainer gifts = new SimpleContainer(27) {
		@Override public boolean stillValid(Player player) { return isAlive() && player.distanceToSqr(SleighEntity.this) < 64; }
	};
	private UUID firstDeer;
	private UUID secondDeer;
	private int bumperCooldown;
	private double lastServerX;
	private double lastServerZ;
	private boolean hasLastServerPos;

	private static final double BOAT_THRUST = 0.04;
	/** A bare sleigh on ice tops out this much faster than a boat on the same block. */
	private static final double ICE_LEAD_OVER_BOAT = 1.15;
	private static final double ICE_THRUST = 0.045;
	private static final double ICE_GLIDE_BONUS = 0.003;
	/** Keeps a fully boosted team on blue ice from outrunning chunk loading. */
	private static final double MAX_GROUND_SPEED = 5.0;

	private Input driverInput = Input.EMPTY;
	private boolean jumpWasDown;
	private float turnRate;
	private @Nullable SleighCourse course;

	public SleighEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> dropItem) {
		super(type, level, dropItem);
	}

	@Override protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(UPGRADES, 0);
		data.define(TEAM_SIZE, 0);
		data.define(STARLIGHT_COUNT, 0);
		data.define(FLYING, false);
		data.define(FIRST_DEER_ID, -1);
		data.define(SECOND_DEER_ID, -1);
	}

	@Override protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("advent_sleigh_upgrades", entityData.get(UPGRADES));
		if (firstDeer != null) output.store("advent_deer_1", net.minecraft.core.UUIDUtil.CODEC, firstDeer);
		if (secondDeer != null) output.store("advent_deer_2", net.minecraft.core.UUIDUtil.CODEC, secondDeer);
		net.minecraft.world.ContainerHelper.saveAllItems(output, gifts.getItems());
	}

	@Override protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(UPGRADES, input.getIntOr("advent_sleigh_upgrades", 0));
		firstDeer = input.read("advent_deer_1", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
		secondDeer = input.read("advent_deer_2", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
		net.minecraft.world.ContainerHelper.loadAllItems(input, gifts.getItems());
	}

	@Override protected boolean canAddPassenger(Entity passenger) {
		return super.canAddPassenger(passenger) && !(passenger instanceof ReindeerEntity);
	}

	@Override public void remove(RemovalReason reason) {
		if (level() instanceof ServerLevel serverLevel) {
			if (reason.shouldDestroy() && entityTags().contains(SANTA_TEAM)) dismissSantaTeam(serverLevel);
			for (var uuid : new UUID[]{firstDeer, secondDeer}) {
				if (uuid != null && serverLevel.getEntity(uuid) instanceof ReindeerEntity deer) {
					deer.removeAttached(HITCHED_TO);
					deer.setHitchedSleighId(-1);
				}
			}
			entityData.set(FIRST_DEER_ID, -1);
			entityData.set(SECOND_DEER_ID, -1);
		}
		super.remove(reason);
	}

	@Override public void destroy(ServerLevel level, Item item) {
		for (var uuid : new UUID[]{firstDeer, secondDeer}) {
			if (uuid != null && level.getEntity(uuid) instanceof ReindeerEntity deer) {
				deer.removeAttached(HITCHED_TO);
				deer.setHitchedSleighId(-1);
			}
		}
		entityData.set(FIRST_DEER_ID, -1);
		entityData.set(SECOND_DEER_ID, -1);
		if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)) {
			for (ItemStack gift : gifts.removeAllItems()) spawnAtLocation(level, gift);
			if (firstDeer != null) spawnAtLocation(level, AdventContent.REINDEER_HARNESS);
			if (secondDeer != null) spawnAtLocation(level, AdventContent.REINDEER_HARNESS);
			int upgrades = entityData.get(UPGRADES);
			ItemStack sleighDrop = new ItemStack(item);
			if (upgrades != 0) {
				var tag = new net.minecraft.nbt.CompoundTag();
				tag.putInt("advent_sleigh_upgrades", upgrades);
				sleighDrop.set(net.minecraft.core.component.DataComponents.ENTITY_DATA,
						net.minecraft.world.item.component.TypedEntityData.of(getType(), tag));
				java.util.List<Component> lore = new java.util.ArrayList<>();
				if (has(BUMPER)) lore.add(Component.literal("Jingle Bell Bumper").withStyle(net.minecraft.ChatFormatting.GOLD));
				if (has(SACK)) lore.add(Component.literal("Gift Sack").withStyle(net.minecraft.ChatFormatting.RED));
				if (has(FLIGHT)) lore.add(Component.literal("Stardust Flight").withStyle(net.minecraft.ChatFormatting.AQUA));
				sleighDrop.set(net.minecraft.core.component.DataComponents.LORE,
						new net.minecraft.world.item.component.ItemLore(lore));
			}
			spawnAtLocation(level, sleighDrop);
		}
		super.destroy(level, net.minecraft.world.item.Items.AIR);
	}

	public boolean showsGiftSack() { return has(SACK); }
	public boolean showsBumper() { return has(BUMPER); }

	private boolean has(int upgrade) { return (entityData.get(UPGRADES) & upgrade) != 0; }

	@Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		ItemStack stack = player.getItemInHand(hand);
		int flag = stack.is(AdventContent.JINGLE_BELL_BUMPER) ? BUMPER : stack.is(AdventContent.GIFT_SACK) ? SACK
				: stack.is(AdventContent.STARDUST) ? FLIGHT : 0;
		if (flag != 0) {
			if (has(flag)) return InteractionResult.FAIL;
			if (player instanceof ServerPlayer serverPlayer) {
				if (flag == FLIGHT && !hasRedNose(serverPlayer.level())) {
					serverPlayer.sendSystemMessage(Component.literal("Hitch a red-nosed reindeer before applying Stardust."), true);
					return InteractionResult.FAIL;
				}
				stack.consume(1, player);
				entityData.set(UPGRADES, entityData.get(UPGRADES) | flag);
				playSound(ModSounds.JINGLE, 1, 1);
				if (flag == FLIGHT) showFlightHint(serverPlayer);
				if (firstDeer != null) AdventSchedule.progress(serverPlayer, "dasher_and_dancer", "hitch");
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(AdventContent.REINDEER_HARNESS)) {
			if (entityTags().contains(SANTA_TEAM)) return InteractionResult.FAIL;
			if (player instanceof ServerPlayer owner) {
				if (secondDeer != null) {
					owner.sendSystemMessage(Component.literal("Your sleigh already has two reindeer hitched."), true);
					return InteractionResult.FAIL;
				}
				UUID selected = stack.get(AdventStorage.HARNESS_TARGET);
				ReindeerEntity deer = selected != null && owner.level().getEntity(selected) instanceof ReindeerEntity found ? found : null;
				if (deer == null) {
					deer = owner.level().getEntitiesOfClass(ReindeerEntity.class, getBoundingBox().inflate(10),
							candidate -> candidate.getOwner() == owner && !candidate.isBaby() && !candidate.isVehicle()
									&& candidate.getAttached(HITCHED_TO) == null).stream()
							.min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
				}
				if (deer == null || deer.getOwner() != owner || deer.isBaby() || deer.isVehicle() || deer.distanceToSqr(this) > 576
						|| deer.getAttached(HITCHED_TO) != null) {
					owner.sendSystemMessage(Component.literal("Right-click a tamed adult reindeer you own, or bring one within 10 blocks."), true);
					return InteractionResult.FAIL;
				}
				hitch(deer);
				if (deer.isRedNosed()) showFlightHint(owner);
				stack.remove(AdventStorage.HARNESS_TARGET);
				stack.consume(1, player);
				if (has(BUMPER) || has(SACK)) AdventSchedule.progress(owner, "dasher_and_dancer", "hitch");
				playSound(ModSounds.JINGLE, 1, 1);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(net.minecraft.world.item.Items.SHEARS) && player.isShiftKeyDown() && firstDeer != null) {
			if (player instanceof ServerPlayer owner) {
				UUID attached = secondDeer == null ? firstDeer : secondDeer;
				if (!(owner.level().getEntity(attached) instanceof ReindeerEntity deer) || deer.getOwner() != owner)
					return InteractionResult.FAIL;
				deer.removeAttached(HITCHED_TO);
				deer.setHitchedSleighId(-1);
				if (secondDeer == null) {
					firstDeer = null;
					entityData.set(FIRST_DEER_ID, -1);
				} else {
					secondDeer = null;
					entityData.set(SECOND_DEER_ID, -1);
				}
				net.christmasmc.christmas.advent.AdventEvents.give(owner, new ItemStack(AdventContent.REINDEER_HARNESS));
			}
			return InteractionResult.SUCCESS;
		}
		if (player.isShiftKeyDown() && has(SACK)) {
			if (player instanceof ServerPlayer owner) {
				owner.openMenu(new SimpleMenuProvider((id, inventory, user) -> ChestMenu.threeRows(id, inventory, gifts),
						Component.literal("Sleigh Gift Sack")));
			}
			return InteractionResult.SUCCESS;
		}
		return super.interact(player, hand, location);
	}

	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<UUID> HITCHED_TO =
			net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.<UUID>builder().persistent(net.minecraft.core.UUIDUtil.CODEC)
					.buildAndRegister(net.christmasmc.christmas.ChristmasMod.id("hitched_sleigh"));

	private void hitch(ReindeerEntity deer) {
		if (firstDeer == null) {
			firstDeer = deer.getUUID();
			entityData.set(FIRST_DEER_ID, deer.getId());
		} else {
			secondDeer = deer.getUUID();
			entityData.set(SECOND_DEER_ID, deer.getId());
		}
		deer.setAttached(HITCHED_TO, getUUID());
		deer.setHitchedSleighId(getId());
	}

	public boolean hitchSantaTeam(ServerLevel level) {
		var lead = ModEntities.REINDEER.create(level, EntitySpawnReason.EVENT);
		var partner = ModEntities.REINDEER.create(level, EntitySpawnReason.EVENT);
		if (lead == null || partner == null) return false;
		lead.setRedNosed(true);
		var leadPosition = resolveDeerTarget(lead, 4.3, 0);
		var partnerPosition = resolveDeerTarget(partner, 2.3, 0);
		if (leadPosition == null || partnerPosition == null) return false;
		lead.snapTo(leadPosition, getYRot(), 0);
		partner.snapTo(partnerPosition, getYRot(), 0);
		lead.addTag(SANTA_TEAM);
		partner.addTag(SANTA_TEAM);
		if (!level.addFreshEntity(lead) || !level.addFreshEntity(partner)) {
			lead.discard();
			partner.discard();
			return false;
		}
		addTag(SANTA_TEAM);
		hitch(lead);
		hitch(partner);
		return true;
	}

	private void dismissSantaTeam(ServerLevel level) {
		removeTag(SANTA_TEAM);
		setNoGravity(false);
		for (UUID id : new UUID[]{firstDeer, secondDeer}) {
			if (id != null && level.getEntity(id) instanceof ReindeerEntity deer && deer.entityTags().contains(SANTA_TEAM)) {
				level.sendParticles(ParticleTypes.SNOWFLAKE, deer.getX(), deer.getY() + 1, deer.getZ(), 18, .4, .5, .4, .04);
				deer.discard();
			}
		}
		firstDeer = null;
		secondDeer = null;
	}

	private ReindeerEntity deer(ServerLevel level, UUID uuid) {
		return uuid != null && level.getEntity(uuid) instanceof ReindeerEntity deer && deer.isAlive() && !deer.isVehicle() ? deer : null;
	}

	private void showFlightHint(ServerPlayer player) {
		player.sendSystemMessage(Component.literal(has(FLIGHT)
				? "Flight ready! Hold jump to climb and back to descend."
				: "Apply Stardust to the sleigh to unlock flight."), true);
	}

	private boolean hasRedNose(ServerLevel level) {
		var first = deer(level, firstDeer);
		var second = deer(level, secondDeer);
		return first != null && first.isRedNosed() || second != null && second.isRedNosed();
	}

	private void updateTeamAndBumper(ServerLevel level) {
		if (firstDeer != null && level.getEntity(firstDeer) instanceof ReindeerEntity deadFirst && !deadFirst.isAlive()) {
			firstDeer = secondDeer;
			secondDeer = null;
		}
		if (secondDeer != null && level.getEntity(secondDeer) instanceof ReindeerEntity deadSecond && !deadSecond.isAlive()) {
			secondDeer = null;
		}
		var first = deer(level, firstDeer);
		var second = deer(level, secondDeer);
		boolean driving = getControllingPassenger() instanceof Player;
		int size = (first == null ? 0 : 1) + (second == null ? 0 : 1);
		entityData.set(TEAM_SIZE, size);
		entityData.set(STARLIGHT_COUNT, (first != null && first.isStarlightFed() ? 1 : 0)
				+ (second != null && second.isStarlightFed() ? 1 : 0));
		entityData.set(FIRST_DEER_ID, first != null ? first.getId() : -1);
		entityData.set(SECOND_DEER_ID, second != null ? second.getId() : -1);
		if (first != null) first.setHitchedSleighId(getId());
		if (second != null) second.setHitchedSleighId(getId());
		placeTeam(first, second, driving);
		boolean flying = driving && has(FLIGHT) && hasRedNose(level);
		if (flying || entityData.get(FLYING)) setNoGravity(flying);
		entityData.set(FLYING, flying);
		if (flying && !onGround() && tickCount % 4 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + .2, getZ(), 4, .65, .25, .65, .04);
			if (getY() >= 192 && getControllingPassenger() instanceof ServerPlayer pilot)
				AdventSchedule.progress(pilot, "up_on_the_housetop", "fly");
		}
		double movedSq = hasLastServerPos
				? (getX() - lastServerX) * (getX() - lastServerX) + (getZ() - lastServerZ) * (getZ() - lastServerZ)
				: 0;
		lastServerX = getX();
		lastServerZ = getZ();
		hasLastServerPos = true;
		double horizontalSpeed = Math.max(getDeltaMovement().horizontalDistance(), Math.sqrt(movedSq));
		if (bumperCooldown > 0) bumperCooldown--;
		if (bumperCooldown == 0 && driving && has(BUMPER) && horizontalSpeed > .15) {
			for (Monster mob : level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(.55))) {
				Vec3 delta = mob.position().subtract(position());
				Vec3 dir = delta.horizontalDistanceSqr() > 1e-6
						? new Vec3(delta.x, 0, delta.z).normalize()
						: Vec3.directionFromRotation(0, getYRot());
				mob.push(dir.x * .85, .32, dir.z * .85);
				mob.syncVelocity = true;
				bumperCooldown = 12;
			}
			if (bumperCooldown != 0) playSound(ModSounds.JINGLE, 1, 1.3f);
		}
	}

	private Vec3 resolveDeerTarget(ReindeerEntity deer, double distance, double side) {
		Vec3 forward = Vec3.directionFromRotation(0, getYRot());
		Vec3 target = position().add(forward.scale(distance)).add(forward.z * side, .03, -forward.x * side);
		for (double yOffset : new double[]{0, 0.5, 1.0}) {
			Vec3 candidate = yOffset == 0 ? target : target.add(0, yOffset, 0);
			if (level().noCollision(deer, deer.getBoundingBox().move(candidate.subtract(deer.position())))) {
				return candidate;
			}
		}
		return null;
	}

	private void placeTeam(ReindeerEntity first, ReindeerEntity second, boolean driving) {
		// Keep the hitch order intact for shears. Only the formation changes.
		if (first == null || second == null) {
			placeDeer(first != null ? first : second, 2.3, 0, driving);
		} else if (first.isRedNosed() != second.isRedNosed()) {
			placeDeer(first.isRedNosed() ? first : second, 4.3, 0, driving);
			placeDeer(first.isRedNosed() ? second : first, 2.3, 0, driving);
		} else {
			placeDeer(first, 2.3, -.62, driving);
			placeDeer(second, 2.3, .62, driving);
		}
	}

	private void placeDeer(ReindeerEntity deer, double distance, double side, boolean driving) {
		if (deer == null) return;
		if (level().isClientSide()) {
			placeDeerClient(deer, distance, side);
			return;
		}
		Vec3 forward = Vec3.directionFromRotation(0, getYRot());
		deer.getNavigation().stop();
		deer.setDeltaMovement(Vec3.ZERO);
		deer.resetFallDistance();
		Vec3 target = resolveDeerTarget(deer, distance, side);
		if (target != null) {
			deer.snapTo(target, getYRot(), 0);
		}
		deer.setYHeadRot(getYRot());
		deer.setYBodyRot(getYRot());
		if (tickCount % (driving ? 6 : 12) == 0 && level() instanceof ServerLevel level) {
			Vec3 lineStart = position().add(forward.scale(.9)).add(0, .48, 0);
			Vec3 lineEnd = deer.position().add(0, .95, 0);
			for (int i = 1; i <= 5; i++) {
				Vec3 point = lineStart.lerp(lineEnd, i / 6.0);
				level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xe3aa57, .65f),
						point.x, point.y, point.z, 1, 0, 0, 0, 0);
			}
		}
	}

	public void positionClientTeam() {
		int firstId = entityData.get(FIRST_DEER_ID);
		int secondId = entityData.get(SECOND_DEER_ID);
		ReindeerEntity first = firstId != -1 && level().getEntity(firstId) instanceof ReindeerEntity d ? d : null;
		ReindeerEntity second = secondId != -1 && level().getEntity(secondId) instanceof ReindeerEntity d ? d : null;
		// Keep the visible teammate in its slot while the other entity loads.
		if (firstId != -1 && secondId != -1 && (first == null || second == null)) {
			placeDeerClient(first, 2.3, -.62);
			placeDeerClient(second, 2.3, .62);
			return;
		}
		placeTeam(first, second, false);
	}

	private void placeDeerClient(ReindeerEntity deer, double distance, double side) {
		if (deer == null || deer.hitchedSleigh() != this) return;
		Vec3 target = resolveDeerTarget(deer, distance, side);
		deer.followSleigh(target != null ? target : deer.position(), getYRot());
	}

	public void setDriverInput(Input input) {
		this.driverInput = input;
	}

	@Override
	public void setInput(boolean left, boolean right, boolean forward, boolean backward) {
		// The local player also sends the standard rowing controls to all boats.
	}

	@Override
	public void tick() {
		boolean driving = this.isLocalInstanceAuthoritative() && this.getControllingPassenger() instanceof Player;
		if (driving) {
			this.drive(this.driverInput);
		} else {
			this.jumpWasDown = false;
			this.turnRate = 0;
		}
		this.driverInput = Input.EMPTY;
		super.tick();
		if (level() instanceof ServerLevel level) {
			if (entityTags().contains(SANTA_TEAM) && !(getFirstPassenger() instanceof AdventEntities.Santa)) {
				dismissSantaTeam(level);
			}
			updateTeamAndBumper(level);
			if (!(getControllingPassenger() instanceof ServerPlayer driver)) {
				course = null;
			} else if (course != null) {
				if (!course.tick(level, this, driver)) course = null;
			} else if (tickCount % 4 == 0) {
				course = SleighCourse.start(level, this);
			}
		}
	}

	private double starlightBoost() {
		return 1 + .25 * entityData.get(STARLIGHT_COUNT);
	}

	private void drive(Input input) {
		boolean hop = input.jump() && !this.jumpWasDown;
		this.jumpWasDown = input.jump();
		if (entityData.get(FLYING) && (input.jump() || !onGround() && !isInWater())) {
			driveFlight(input);
			return;
		}
		Vec3 motion = this.getDeltaMovement();
		boolean afloat = this.isInWater();
		boolean grounded = this.onGround() && !afloat;
		int steering = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
		double speed = motion.horizontalDistance();

		Surface surface = afloat ? Surface.WATER : grounded ? this.surface() : Surface.GROUND;
		double boost = afloat ? 1 : starlightBoost();
		if (surface == Surface.SNOW || surface == Surface.ICE) boost *= 1 + .45 * entityData.get(TEAM_SIZE);
		// On ice, outrun a boat on the same block: vanilla boats glide by the block's friction.
		double friction = surface == Surface.ICE ? this.level().getBlockState(this.getOnPos()).getBlock().getFriction() : 0;
		double baseTop = surface == Surface.ICE ? Math.max(surface.topSpeed, ICE_LEAD_OVER_BOAT * boatTopSpeedOn(friction)) : surface.topSpeed;
		double thrust = surface == Surface.ICE ? Math.max(surface.thrust, ICE_THRUST) : surface.thrust;
		double glide = surface == Surface.ICE ? Math.clamp(friction + ICE_GLIDE_BONUS, surface.glide, 0.995) : surface.glide;
		float turn = grounded || afloat ? 4.0f + 2.5f * (float) Math.min(speed / baseTop, 1) : 1.5f;
		this.turnRate = Mth.lerp(0.45f, this.turnRate, steering * turn);
		this.setYRot(this.getYRot() + this.turnRate);

		if (!grounded && !afloat) {
			// Boat physics applies 0.9 drag in the air. Keep most speed through a hop.
			this.setDeltaMovement(motion.multiply(0.98 / 0.9, 1, 0.98 / 0.9));
			return;
		}

		Vec3 forward = Vec3.directionFromRotation(0, this.getYRot());
		double along = motion.dot(forward);
		Vec3 sideways = new Vec3(motion.x, 0, motion.z).subtract(forward.scale(along));
		double vertical = motion.y;

		if (input.backward() && speed > 0.055 && along >= -0.035) {
			along *= 0.66;
			sideways = sideways.scale(0.66);
		} else if (input.backward() != input.forward()) {
			along += input.forward() ? thrust * boost : -0.032;
		}

		double topSpeed = Math.min(baseTop * boost, MAX_GROUND_SPEED);
		along = Math.clamp(along * glide, -0.15, topSpeed);
		Vec3 horizontal = forward.scale(along).add(sideways.scale(surface.sideGrip));
		double newSpeed = horizontal.horizontalDistance();
		if (newSpeed > topSpeed) {
			horizontal = horizontal.scale(topSpeed / newSpeed);
		} else if (newSpeed < 0.004) {
			horizontal = Vec3.ZERO;
		}

		if (hop && grounded) {
			vertical = 0.36;
			this.level().playLocalSound(this, ModSounds.SLEIGH_HOP, this.getSoundSource(), 0.45f, 1.15f);
		}
		if (surface == Surface.SNOW && newSpeed > 0.23 && this.level().isClientSide()) {
			this.spraySnow(forward, horizontal, sideways.horizontalDistance() > 0.10);
		}
		this.setDeltaMovement(horizontal.x, vertical, horizontal.z);
	}

	/** The speed a vanilla boat settles at on a block: its 0.04 forward push against the block's friction. */
	public static double boatTopSpeedOn(double friction) {
		return BOAT_THRUST * friction / (1 - friction);
	}

	private void driveFlight(Input input) {
		if (!(getControllingPassenger() instanceof Player pilot)) return;
		float steering = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
		turnRate = Mth.lerp(.35f, turnRate, steering * 4);
		setYRot(getYRot() + turnRate);
		float pitch = Math.clamp(pilot.getXRot(), -55, 55);
		Vec3 aim = Vec3.directionFromRotation(pitch, getYRot());
		boolean santaGear = pilot.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(AdventContent.SANTA_HAT)
				&& pilot.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(AdventContent.SANTA_COAT);
		double speed = input.forward() ? (santaGear ? .92 : .66) * starlightBoost() : input.backward() ? .12 : .30;
		double rise = input.jump() ? .31 : input.backward() ? -.25 : aim.y * speed - .035;
		if (getY() > level().getMaxY() + 32) rise = Math.min(0, rise);
		var next = new Vec3(aim.x * speed, rise, aim.z * speed);
		setDeltaMovement(getDeltaMovement().lerp(next, .22));
	}

	private Surface surface() {
		BlockState support = this.level().getBlockState(this.getOnPos());
		if (support.is(BlockTags.SNOW) || this.level().getBlockState(this.blockPosition()).is(BlockTags.SNOW)) {
			return Surface.SNOW;
		}
		return support.is(BlockTags.ICE) ? Surface.ICE : Surface.GROUND;
	}

	private void spraySnow(Vec3 forward, Vec3 motion, boolean sliding) {
		for (int side = -1; side <= 1; side += 2) {
			double x = this.getX() - 0.65 * forward.x + 0.42 * side * forward.z;
			double z = this.getZ() - 0.65 * forward.z - 0.42 * side * forward.x;
			double spray = sliding ? 0.17 : 0.07;
			this.level().addParticle(ParticleTypes.SNOWFLAKE, x, this.getY() + 0.06, z,
					-motion.x * 0.35 + spray * side * forward.z, 0.035, -motion.z * 0.35 - spray * side * forward.x);
		}
	}

	@Override
	public float getGroundFriction() {
		float friction = super.getGroundFriction();
		// Keep the boat's ground detection and use the runners' grip while occupied.
		if (friction > 0 && this.getControllingPassenger() instanceof Player) {
			return this.onGround() ? 1.0f : 0.9f;
		}
		return friction;
	}

	@Override
	public float maxUpStep() {
		return 0.5f;
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return 0.375;
	}

	@Override
	protected float getSinglePassengerXOffset() {
		return 0.2f;
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		if (passenger instanceof Player && this.isLocalInstanceAuthoritative()) {
			passenger.setYRot(passenger.getYRot() + this.turnRate);
			passenger.setYHeadRot(passenger.getYHeadRot() + this.turnRate);
		}
		super.positionRider(passenger, moveFunction);
	}

	private enum Surface {
		// Top speed, thrust, forward retention, lateral retention.
		SNOW(0.57, 0.049, 0.975, 0.83),
		ICE(0.73, 0.041, 0.987, 0.94),
		GROUND(0.25, 0.051, 0.85, 0.58),
		WATER(0.16, 0.036, 0.95, 0.55);

		private final double topSpeed;
		private final double thrust;
		private final double glide;
		private final double sideGrip;

		Surface(double topSpeed, double thrust, double glide, double sideGrip) {
			this.topSpeed = topSpeed;
			this.thrust = thrust;
			this.glide = glide;
			this.sideGrip = sideGrip;
		}
	}
}
