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

/**
 * A two-seat runner sled with the boat's mounting, collision and vehicle synchronization. Up to nine
 * reindeer can be hitched, like the team in the stories: a red nose leads alone and the rest run in pairs.
 */
public class SleighEntity extends Boat {
	/** Rudolph plus Dasher, Dancer, Prancer, Vixen, Comet, Cupid, Donner and Blitzen. */
	public static final int MAX_TEAM = 9;
	/** Santa's team, hitched from the sleigh outward so the pairs read front to back as in the poem. */
	private static final String[] SANTA_PAIRS = {"Donner", "Blitzen", "Comet", "Cupid", "Prancer", "Vixen", "Dasher", "Dancer"};
	private static final double FIRST_ROW = 2.3;
	private static final double ROW_SPACING = 2.0;
	private static final double PAIR_SIDE = .62;
	static final String SANTA_TEAM = "christmas.santa_team";
	private static final int BUMPER = 1;
	private static final int SACK = 2;
	private static final int FLIGHT = 4;
	private static final EntityDataAccessor<Integer> UPGRADES = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TEAM_SIZE = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> STARLIGHT_COUNT = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HAS_LEADER = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.BOOLEAN);
	/** Entity ids in formation order: the leader first when there is one, then the rows from the sleigh outward. */
	@SuppressWarnings("unchecked")
	private static final EntityDataAccessor<Integer>[] DEER_IDS = new EntityDataAccessor[MAX_TEAM];
	static {
		for (int i = 0; i < MAX_TEAM; i++) DEER_IDS[i] = SynchedEntityData.defineId(SleighEntity.class, EntityDataSerializers.INT);
	}
	private final SimpleContainer gifts = new SimpleContainer(27) {
		@Override public boolean stillValid(Player player) { return isAlive() && player.distanceToSqr(SleighEntity.this) < 64; }
	};
	/** Hitched reindeer in hitch order. Shears unhitch the most recent one. */
	private final java.util.List<UUID> team = new java.util.ArrayList<>();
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
		data.define(HAS_LEADER, false);
		for (var id : DEER_IDS) data.define(id, -1);
	}

	@Override protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("advent_sleigh_upgrades", entityData.get(UPGRADES));
		if (!team.isEmpty()) output.store("advent_team", net.minecraft.core.UUIDUtil.CODEC.listOf(), java.util.List.copyOf(team));
		net.minecraft.world.ContainerHelper.saveAllItems(output, gifts.getItems());
	}

	@Override protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(UPGRADES, input.getIntOr("advent_sleigh_upgrades", 0));
		team.clear();
		input.read("advent_team", net.minecraft.core.UUIDUtil.CODEC.listOf()).ifPresent(team::addAll);
		// Sleighs saved before larger teams kept two fixed slots.
		input.read("advent_deer_1", net.minecraft.core.UUIDUtil.CODEC).ifPresent(team::add);
		input.read("advent_deer_2", net.minecraft.core.UUIDUtil.CODEC).ifPresent(team::add);
		while (team.size() > MAX_TEAM) team.removeLast();
		net.minecraft.world.ContainerHelper.loadAllItems(input, gifts.getItems());
	}

	@Override protected boolean canAddPassenger(Entity passenger) {
		return super.canAddPassenger(passenger) && !(passenger instanceof ReindeerEntity);
	}

	@Override public void remove(RemovalReason reason) {
		if (level() instanceof ServerLevel serverLevel) {
			if (reason.shouldDestroy() && entityTags().contains(SANTA_TEAM)) dismissSantaTeam(serverLevel);
			releaseTeam(serverLevel);
		}
		super.remove(reason);
	}

	/** Unhitches every reindeer without forgetting the hitch count, which the harness drops still need. */
	private void releaseTeam(ServerLevel level) {
		for (var uuid : team) {
			if (level.getEntity(uuid) instanceof ReindeerEntity deer) {
				deer.removeAttached(HITCHED_TO);
				deer.setHitchedSleighId(-1);
			}
		}
		for (var id : DEER_IDS) entityData.set(id, -1);
	}

	@Override public void destroy(ServerLevel level, Item item) {
		releaseTeam(level);
		// Santa's flyby sleigh and team were never crafted, so breaking it gives nothing back.
		if (!entityTags().contains(SANTA_TEAM) && level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)) {
			for (ItemStack gift : gifts.removeAllItems()) spawnAtLocation(level, gift);
			for (int i = 0; i < team.size(); i++) spawnAtLocation(level, AdventContent.REINDEER_HARNESS);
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
				if (!team.isEmpty()) AdventSchedule.progress(serverPlayer, "dasher_and_dancer", "hitch");
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(AdventContent.REINDEER_HARNESS)) {
			if (entityTags().contains(SANTA_TEAM)) return InteractionResult.FAIL;
			if (player instanceof ServerPlayer owner) {
				if (team.size() >= MAX_TEAM) {
					owner.sendSystemMessage(Component.literal("Your sleigh already pulls a full team of nine, just like Santa's!"), true);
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
				else owner.sendSystemMessage(Component.literal(team.size() + " of " + MAX_TEAM + " reindeer hitched."), true);
				stack.remove(AdventStorage.HARNESS_TARGET);
				stack.consume(1, player);
				if (has(BUMPER) || has(SACK)) AdventSchedule.progress(owner, "dasher_and_dancer", "hitch");
				if (team.size() >= MAX_TEAM) AdventSchedule.progress(owner, "now_dash_away_all", "team");
				playSound(ModSounds.JINGLE, 1, 1);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(net.minecraft.world.item.Items.SHEARS) && player.isShiftKeyDown() && !team.isEmpty()) {
			if (player instanceof ServerPlayer owner) {
				UUID attached = team.getLast();
				if (!(owner.level().getEntity(attached) instanceof ReindeerEntity deer) || deer.getOwner() != owner)
					return InteractionResult.FAIL;
				deer.removeAttached(HITCHED_TO);
				deer.setHitchedSleighId(-1);
				team.removeLast();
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

	/**
	 * Loads this class during mod start-up so {@link #HITCHED_TO} is registered before any saved reindeer is read.
	 * Otherwise a hitched reindeer loaded before the first sleigh loses its hitch as an unknown attachment.
	 */
	public static void initialize() {}

	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<UUID> HITCHED_TO =
			net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.<UUID>builder().persistent(net.minecraft.core.UUIDUtil.CODEC)
					.buildAndRegister(net.christmasmc.christmas.ChristmasMod.id("hitched_sleigh"));

	private void hitch(ReindeerEntity deer) {
		team.add(deer.getUUID());
		deer.setAttached(HITCHED_TO, getUUID());
		deer.setHitchedSleighId(getId());
	}

	public int teamSize() { return team.size(); }

	/** Hitches Rudolph and the eight reindeer from the poem, already in their formation. */
	public boolean hitchSantaTeam(ServerLevel level) {
		var members = new java.util.ArrayList<ReindeerEntity>();
		for (int i = 0; i <= SANTA_PAIRS.length; i++) {
			var deer = ModEntities.REINDEER.create(level, EntitySpawnReason.EVENT);
			if (deer == null) return false;
			boolean rudolph = i == SANTA_PAIRS.length;
			deer.setRedNosed(rudolph);
			deer.setCustomName(Component.literal(rudolph ? "Rudolph" : SANTA_PAIRS[i]));
			deer.addTag(SANTA_TEAM);
			members.add(deer);
		}
		// The leader goes first in formation order, then the pairs from the sleigh outward.
		var formation = new java.util.ArrayList<ReindeerEntity>();
		formation.add(members.getLast());
		formation.addAll(members.subList(0, SANTA_PAIRS.length));
		for (int slot = 0; slot < formation.size(); slot++) {
			var deer = formation.get(slot);
			Vec3 offset = slotOffset(slot, formation.size(), true);
			Vec3 target = resolveDeerTarget(deer, offset.x, offset.z);
			// High in the sky the slots are clear. Over a ridge, the team still flies through until clear air.
			if (target == null) target = slotPosition(offset.x, offset.z);
			deer.snapTo(target, getYRot(), 0);
		}
		for (var deer : formation) {
			if (!level.addFreshEntity(deer)) {
				formation.forEach(Entity::discard);
				return false;
			}
		}
		addTag(SANTA_TEAM);
		for (var deer : members) hitch(deer);
		return true;
	}

	private void dismissSantaTeam(ServerLevel level) {
		removeTag(SANTA_TEAM);
		setNoGravity(false);
		for (UUID id : team) {
			if (level.getEntity(id) instanceof ReindeerEntity deer && deer.entityTags().contains(SANTA_TEAM)) {
				level.sendParticles(ParticleTypes.SNOWFLAKE, deer.getX(), deer.getY() + 1, deer.getZ(), 18, .4, .5, .4, .04);
				deer.discard();
			}
		}
		team.clear();
		for (var id : DEER_IDS) entityData.set(id, -1);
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
		for (UUID id : team) {
			var deer = deer(level, id);
			if (deer != null && deer.isRedNosed()) return true;
		}
		return false;
	}

	private void updateTeamAndBumper(ServerLevel level) {
		team.removeIf(id -> level.getEntity(id) instanceof ReindeerEntity dead && !dead.isAlive());
		var present = new java.util.ArrayList<ReindeerEntity>();
		for (UUID id : team) {
			var deer = deer(level, id);
			if (deer != null) present.add(deer);
		}
		boolean driving = getControllingPassenger() instanceof Player;
		boolean leader = hasLeader(present);
		var formation = formation(present, leader);
		entityData.set(TEAM_SIZE, formation.size());
		entityData.set(STARLIGHT_COUNT, (int) formation.stream().filter(ReindeerEntity::isStarlightFed).count());
		entityData.set(HAS_LEADER, leader);
		for (int slot = 0; slot < MAX_TEAM; slot++) {
			entityData.set(DEER_IDS[slot], slot < formation.size() ? formation.get(slot).getId() : -1);
		}
		for (int slot = 0; slot < formation.size(); slot++) {
			var deer = formation.get(slot);
			deer.setHitchedSleighId(getId());
			Vec3 offset = slotOffset(slot, formation.size(), leader);
			placeDeer(deer, offset.x, offset.z, driving);
		}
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
		Vec3 target = slotPosition(distance, side);
		for (double yOffset : new double[]{0, 0.5, 1.0}) {
			Vec3 candidate = yOffset == 0 ? target : target.add(0, yOffset, 0);
			if (level().noCollision(deer, deer.getBoundingBox().move(candidate.subtract(deer.position())))) {
				return candidate;
			}
		}
		return null;
	}

	/**
	 * Orders the team for its harness without touching the hitch order, which shears rely on. A red nose
	 * leads alone when the rest of the team has ordinary noses; otherwise everyone runs in pairs.
	 */
	private static boolean hasLeader(java.util.List<ReindeerEntity> present) {
		return present.size() > 1 && present.stream().anyMatch(ReindeerEntity::isRedNosed)
				&& !present.stream().allMatch(ReindeerEntity::isRedNosed);
	}

	private static java.util.List<ReindeerEntity> formation(java.util.List<ReindeerEntity> present, boolean leader) {
		if (!leader) return present;
		var red = present.stream().filter(ReindeerEntity::isRedNosed).findFirst().orElseThrow();
		var ordered = new java.util.ArrayList<ReindeerEntity>(present.size());
		ordered.add(red);
		for (var deer : present) if (deer != red) ordered.add(deer);
		return ordered;
	}

	/**
	 * Distance ahead (x) and sideways offset (z) for a formation slot. The pairs fill rows from the
	 * sleigh outward; an odd reindeer runs alone in the front row; the leader runs ahead of everyone.
	 */
	static Vec3 slotOffset(int slot, int size, boolean leader) {
		int rest = leader ? size - 1 : size;
		int rows = (rest + 1) / 2;
		if (leader && slot == 0) return new Vec3(FIRST_ROW + ROW_SPACING * rows, 0, 0);
		int index = leader ? slot - 1 : slot;
		int row = index / 2;
		boolean single = rest % 2 == 1 && index == rest - 1;
		return new Vec3(FIRST_ROW + ROW_SPACING * row, 0, single ? 0 : index % 2 == 0 ? -PAIR_SIDE : PAIR_SIDE);
	}

	private Vec3 slotPosition(double distance, double side) {
		Vec3 forward = Vec3.directionFromRotation(0, getYRot());
		return position().add(forward.scale(distance)).add(forward.z * side, .03, -forward.x * side);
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
		int size = Math.min(entityData.get(TEAM_SIZE), MAX_TEAM);
		boolean leader = entityData.get(HAS_LEADER);
		// The server sends the formation order, so teammates keep their slots while others are still loading.
		for (int slot = 0; slot < size; slot++) {
			int id = entityData.get(DEER_IDS[slot]);
			if (id != -1 && level().getEntity(id) instanceof ReindeerEntity deer) {
				Vec3 offset = slotOffset(slot, size, leader);
				placeDeerClient(deer, offset.x, offset.z);
			}
		}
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
				// Without Santa aboard, the flyby is over: the whole team leaves instead of littering the world.
				dismissSantaTeam(level);
				level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + .5, getZ(), 24, .8, .4, .8, .04);
				discard();
				return;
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

	/** The first two fed reindeer add 25% each; further ones add less so a full team stays controllable. */
	private double starlightBoost() {
		int fed = entityData.get(STARLIGHT_COUNT);
		return 1 + .25 * Math.min(fed, 2) + .05 * Math.max(fed - 2, 0);
	}

	/** Each of the first two reindeer adds 45% on snow and ice; the rest of the team adds a little more each. */
	private double teamBoost() {
		int size = entityData.get(TEAM_SIZE);
		return 1 + .45 * Math.min(size, 2) + .08 * Math.max(size - 2, 0);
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
		if (surface == Surface.SNOW || surface == Surface.ICE) boost *= teamBoost();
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
