package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.world.HolidayExploration;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class AdventWorld {
	private static final TagKey<Structure> OUTPOST = TagKey.create(Registries.STRUCTURE, ChristmasMod.id("north_pole_outpost"));
	private static final AttachmentType<List<BlockPos>> OUTPOSTS = positions("outposts");
	private static final AttachmentType<List<BlockPos>> OFFERINGS = positions("offerings");
	private static final AttachmentType<Long> CALMED = AttachmentRegistry.<Long>builder()
			.persistent(Codec.LONG).buildAndRegister(ChristmasMod.id("blizzard_calmed_until"));
	private static final AttachmentType<Long> LAST_FLYBY_DAY = AttachmentRegistry.<Long>builder()
			.persistent(Codec.LONG).copyOnDeath().buildAndRegister(ChristmasMod.id("last_santa_flyby_day"));

	private AdventWorld() {}

	private static AttachmentType<List<BlockPos>> positions(String name) {
		return AttachmentRegistry.<List<BlockPos>>builder().persistent(BlockPos.CODEC.listOf())
				.buildAndRegister(ChristmasMod.id(name));
	}

	private static List<BlockPos> append(List<BlockPos> existing, BlockPos position) {
		List<BlockPos> updated = new ArrayList<>(existing);
		updated.add(position.immutable());
		return List.copyOf(updated);
	}

	public static void initialize() {
		// The old lifetime flag has no date and also counted visits to the hearth.
		AttachmentRegistry.<Boolean>builder().persistent(Codec.BOOL).buildAndRegister(ChristmasMod.id("santa_flyby"));
		// Older saves carry this decoration bitmask on explored chunks. Keep it readable.
		AttachmentRegistry.<Integer>builder().persistent(Codec.INT).buildAndRegister(ChristmasMod.id("advent_generated"));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (!level.dimension().equals(Level.OVERWORLD) || level.getGameTime() % 20 != 0) return;
			int day = AdventSchedule.day(level.getServer());
			for (var player : level.players()) {
				if (player.isSpectator()) continue;
				HolidayExploration.activateNearby(level, player);
				if (day >= 5 && blizzard(level, player.blockPosition())) storm(level, player, day);
				if (day >= 6) {
					for (BlockPos workshop : level.getAttachedOrElse(OUTPOSTS, List.of())) {
						if (entranceDistance(workshop, player.blockPosition()))
							AdventSchedule.progress(player, "secret_of_the_north", "enter");
					}
				}
				if (day == AdventSchedule.LAST_DAY) visit(level, player);
			}
			if (day == AdventSchedule.LAST_DAY) {
				for (var player : level.players()) {
					for (var gift : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64),
							item -> item.entityTags().contains("christmas.airdrop"))) {
						if (gift.onGround()) {
							gift.setNoGravity(false);
							gift.removeTag("christmas.airdrop");
						} else {
							// Keep the sideways toss Santa gave it so the present still drifts toward its player.
							gift.setDeltaMovement(gift.getDeltaMovement().x, -.28, gift.getDeltaMovement().z);
							level.sendParticles(ParticleTypes.CLOUD, gift.getX(), gift.getY() + .8, gift.getZ(), 5, .3, .12, .3, .01);
						}
					}
				}
			}
		});
	}

	private static boolean entranceDistance(BlockPos workshop, BlockPos player) {
		return Math.abs(workshop.getX() - player.getX()) <= 5 && Math.abs(workshop.getZ() - player.getZ()) <= 5
				&& player.getY() >= workshop.getY() && player.getY() < workshop.getY() + 4;
	}

	static BlockPos spawnSpot(ServerLevel level, BlockPos near) {
		if (!level.isLoaded(near)) return null;
		BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near);
		// Snow layers, grass and torches sit above the heightmap without blocking movement, so they count as open.
		if (!standingRoom(level, spot) || !standingRoom(level, spot.above())) return null;
		return spot;
	}

	private static boolean standingRoom(ServerLevel level, BlockPos pos) {
		var state = level.getBlockState(pos);
		return state.isAir() || (state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty());
	}

	public static void rememberOutpost(ServerLevel level, BlockPos center) {
		var known = level.getAttachedOrElse(OUTPOSTS, List.of());
		if (!known.contains(center)) level.setAttached(OUTPOSTS, append(known, center));
	}

	static void pointToWorkshop(ServerPlayer player, ItemStack compass) {
		ServerLevel level = player.level().getServer().overworld();
		var closest = level.getAttachedOrElse(OUTPOSTS, List.of()).stream()
				.min(Comparator.comparingDouble(pos -> pos.distSqr(player.blockPosition())));
		BlockPos target = closest.orElseGet(() -> locateOutpost(level, player.blockPosition()));
		if (target == null) {
			compass.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
			player.sendSystemMessage(Component.literal("No workshop nearby. Try a snowier part of the Overworld."), true);
			return;
		}
		compass.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER,
				new net.minecraft.world.item.component.LodestoneTracker(java.util.Optional.of(
						net.minecraft.core.GlobalPos.of(Level.OVERWORLD, target)), false));
		Direction direction = Direction.getApproximateNearest(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
		player.sendSystemMessage(Component.literal("North Pole Outpost • " + direction.getName() + " • "
				+ target.getX() + ", " + target.getY() + ", " + target.getZ()), true);
	}

	private static BlockPos locateOutpost(ServerLevel level, BlockPos origin) {
		// The locate result is a chunk corner at Y=0. Read the piece without generating terrain.
		var result = level.findNearestMapStructure(OUTPOST, origin, 16, false);
		if (result == null) return null;
		var pos = ChunkPos.containing(result);
		var chunk = level.getChunk(pos.x(), pos.z(), ChunkStatus.STRUCTURE_STARTS, true);
		var outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(ResourceKey.create(Registries.STRUCTURE, OUTPOST.location()));
		var start = chunk.getStartForStructure(outpost.value());
		if (start == null || start.getPieces().isEmpty()) return result;
		var bounds = start.getPieces().getFirst().getBoundingBox();
		return bounds.getCenter().atY(bounds.minY() + 1);
	}

	public static boolean blizzard(ServerLevel level, BlockPos pos) {
		return AdventSchedule.unlocked(level, 5) && level.dimension().equals(Level.OVERWORLD)
				&& level.getGameTime() >= level.getAttachedOrElse(CALMED, 0L)
				&& Math.floorMod(level.getOverworldClockTime(), 24_000) < 6_000
				&& level.getBiome(pos).is(ConventionalBiomeTags.IS_SNOWY);
	}

	public static void calm(ServerLevel level) {
		level.setAttached(CALMED, level.getGameTime() + 12_000);
	}

	private static void storm(ServerLevel level, ServerPlayer player, int day) {
		BlockPos pos = player.blockPosition();
		level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 3, player.getZ(), 75, 9, 3, 9, .07);
		AdventTools.freezeWater(level, pos, 3, false);
		if (level.getGameTime() % 100 != 0) return;
		level.playSound(null, pos, SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, .9f, .65f);
		if (level.getRandom().nextInt(5) == 0 && level.getDifficulty() != Difficulty.PEACEFUL
				&& level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, player.getBoundingBox().inflate(20)).size() < 5) {
			var spot = spawnSpot(level, pos.offset(level.getRandom().nextBoolean() ? 18 : -18, 0, level.getRandom().nextInt(17) - 8));
			if (spot != null) net.minecraft.world.entity.EntityTypes.STRAY.spawn(level, spot, EntitySpawnReason.EVENT);
		}
		if (day >= 6 && level.getRandom().nextInt(70) == 0) player.spawnAtLocation(level, new ItemStack(AdventContent.STARDUST));
	}

	static boolean prepareSanta(ServerPlayer player, BlockPos plate) {
		ServerLevel level = player.level();
		if (AdventSchedule.day(level.getServer()) < 6 || !level.isDarkOutside() || !hasHearth(level, plate)) {
			player.sendSystemMessage(Component.literal("Set the plate down after dark within 5 blocks of a chimney, fireplace and Cozy tree."), true);
			return false;
		}
		var offerings = level.getAttachedOrElse(OFFERINGS, List.of());
		if (offerings.contains(plate)) return false;
		level.setAttached(OFFERINGS, append(offerings, plate));
		player.sendSystemMessage(Component.literal("Santa’s milk and cookies are ready."), true);
		AdventSchedule.progress(player, "cookies_for_santa", "set_out");
		return true;
	}

	private static boolean hasHearth(ServerLevel level, BlockPos plate) {
		boolean chimney = false, fireplace = false;
		for (var pos : BlockPos.betweenClosed(plate.offset(-5, -4, -5), plate.offset(5, 5, 5))) {
			if (!level.isLoaded(pos) || pos.distSqr(plate) > 25) continue;
			var state = level.getBlockState(pos);
			chimney |= state.is(AdventContent.CHIMNEY);
			fireplace |= state.is(AdventContent.FIREPLACE);
			if (chimney && fireplace) return AdventEvents.cozyTree(level, plate, 5);
		}
		return false;
	}

	private static void visit(ServerLevel level, ServerPlayer player) {
		var offerings = level.getAttachedOrElse(OFFERINGS, List.of());
		for (BlockPos plate : offerings) {
			if (!plate.closerToCenterThan(player.position(), 24) || !level.isLoaded(plate)) continue;
			if (!level.getBlockState(plate).is(AdventContent.MILK_AND_COOKIES) || !hasHearth(level, plate)) continue;
			var spot = spawnSpot(level, plate.offset(3, 0, 1));
			if (spot == null || !level.getBlockState(spot.above(2)).isAir()) continue;
			var santa = AdventEntities.SANTA.spawn(level, spot, EntitySpawnReason.EVENT);
			if (santa == null) continue;
			santa.addTag(VISITING_SANTA);
			santa.laugh(1.5f);
			var updated = new ArrayList<>(offerings);
			updated.remove(plate);
			level.removeBlock(plate, false);
			level.setAttached(OFFERINGS, List.copyOf(updated));
			player.sendSystemMessage(Component.literal("Santa has arrived! Visit empty-handed to make your Christmas wish."), false);
			return;
		}
		long today = Math.floorDiv(level.getOverworldClockTime(), 24_000);
		if (player.getAttachedOrElse(LAST_FLYBY_DAY, Long.MIN_VALUE) >= today
				|| !level.canSeeSky(player.blockPosition()) || level.getRandom().nextInt(90) != 0) return;
		if (startFlyby(level, player.blockPosition().offset(-20, 18, 0))) {
			player.setAttached(LAST_FLYBY_DAY, today);
			AdventSchedule.progress(player, "here_comes_santa_claus", "flyby");
		}
	}

	/** Tags Santa by how he arrived, so a flyby never removes the Santa who came for milk and cookies. */
	public static final String FLYBY_SANTA = "christmas.flyby_santa";
	public static final String VISITING_SANTA = "christmas.visiting_santa";

	public static boolean startFlyby(ServerLevel level, BlockPos air) {
		if (!level.isLoaded(air) || !level.getBlockState(air).isAir()) return false;
		// Flyby Santas left standing by older versions of the mod are cleared before a new one flies in.
		for (var leftover : level.getEntitiesOfClass(AdventEntities.Santa.class, new net.minecraft.world.phys.AABB(air).inflate(96),
				santa -> !santa.isPassenger() && !santa.entityTags().contains(VISITING_SANTA)
						&& (santa.entityTags().contains(FLYBY_SANTA) || !santa.hasCustomName()))) {
			level.sendParticles(ParticleTypes.END_ROD, leftover.getX(), leftover.getY() + 1, leftover.getZ(), 30, .6, .8, .6, .06);
			leftover.discard();
		}
		var santa = AdventEntities.SANTA.create(level, EntitySpawnReason.EVENT);
		var sleigh = ModEntities.SLEIGH.create(level, EntitySpawnReason.EVENT);
		if (santa == null || sleigh == null) return false;
		santa.addTag(FLYBY_SANTA);
		santa.snapTo(air, -90, 0);
		sleigh.snapTo(air, -90, 0);
		sleigh.setNoGravity(true);
		if (level.addFreshEntity(sleigh) && level.addFreshEntity(santa) && santa.startRiding(sleigh, true, true)
				&& sleigh.hitchSantaTeam(level)) {
			santa.startFlyby();
			return true;
		}
		santa.discard();
		sleigh.discard();
		return false;
	}
}
