package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModEntities;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

public final class AdventWorld {
	private static final AttachmentType<Integer> DECORATED = AttachmentRegistry.<Integer>builder()
			.persistent(Codec.INT).buildAndRegister(ChristmasMod.id("advent_generated"));
	private static final AttachmentType<List<BlockPos>> OUTPOSTS = positions("outposts");
	private static final AttachmentType<List<BlockPos>> OFFERINGS = positions("offerings");
	private static final AttachmentType<Long> CALMED = AttachmentRegistry.<Long>builder()
			.persistent(Codec.LONG).buildAndRegister(ChristmasMod.id("blizzard_calmed_until"));
	private static final AttachmentType<Boolean> FLYBY = AttachmentRegistry.<Boolean>builder()
			.persistent(Codec.BOOL).copyOnDeath().buildAndRegister(ChristmasMod.id("santa_flyby"));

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
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (!level.dimension().equals(Level.OVERWORLD) || level.getGameTime() % 20 != 0) return;
			int day = AdventSchedule.day(level.getServer());
			if (day == 0) return;
			Set<ChunkPos> visited = new HashSet<>();
			for (var player : level.players()) {
				if (player.isSpectator()) continue;
				var center = player.chunkPosition();
				for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
					var pos = new ChunkPos(center.x() + dx, center.z() + dz);
					if (visited.add(pos)) decorateChunk(level, pos, day);
				}
				if (day >= 9 && blizzard(level, player.blockPosition())) storm(level, player, day);
				if (day >= 11) {
					for (BlockPos workshop : level.getAttachedOrElse(OUTPOSTS, List.of())) {
						if (entranceDistance(workshop, player.blockPosition()))
							AdventSchedule.progress(player, "secret_of_the_north", "enter");
					}
				}
				if (day == 13) visit(level, player);
			}
			if (day == 13) {
				for (var player : level.players()) {
					for (var gift : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64),
							item -> item.entityTags().contains("christmas.airdrop"))) {
						if (gift.onGround()) {
							gift.setNoGravity(false);
							gift.removeTag("christmas.airdrop");
						} else {
							gift.setDeltaMovement(0, -.28, 0);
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
		if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()) return null;
		return spot;
	}

	private static void decorateChunk(ServerLevel world, ChunkPos pos, int day) {
		LevelChunk chunk = world.getChunkSource().getChunkNow(pos.x(), pos.z());
		if (chunk == null) return;
		int milestones = chunk.getAttachedOrElse(DECORATED, 0);
		int target = day >= 11 ? 7 : day >= 8 ? 3 : 1;
		if (milestones == target) return;
		BlockPos surface = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				new BlockPos(pos.getMiddleBlockX(), world.getSeaLevel(), pos.getMiddleBlockZ()));
		var biome = world.getBiome(surface);
		long seed = world.getSeed() ^ pos.pack() * 0x6e17207dL;
		if ((milestones & 1) == 0 && biome.is(ConventionalBiomeTags.IS_SNOWY))
			veins(world, pos, RandomSource.create(seed ^ 13), AdventContent.PEPPERMINT_ORE, 9, 8, 55);
		if (day >= 8 && (milestones & 2) == 0 && (biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.ICE_SPIKES)))
			veins(world, pos, RandomSource.create(seed ^ 20), AdventContent.PERMAFROST_ORE, 5, -22, 35);
		if (day >= 11 && (milestones & 4) == 0 && (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES))
				&& workshopChunk(Math.floorDiv(pos.x(), 8), Math.floorDiv(pos.z(), 8), world.getSeed()).equals(pos)) placeWorkshop(world, surface);
		chunk.setAttached(DECORATED, milestones | target);
	}

	private static void veins(ServerLevel level, ChunkPos chunk, RandomSource random, Block ore, int tries, int low, int high) {
		for (int attempt = 0; attempt < tries; attempt++) {
			int x = chunk.getMinBlockX() + 2 + random.nextInt(12);
			int y = low + random.nextInt(high - low);
			int z = chunk.getMinBlockZ() + 2 + random.nextInt(12);
			for (int bit = 0; bit < 6; bit++) {
				BlockPos pos = new BlockPos(x + random.nextInt(3) - 1, y + random.nextInt(3) - 1, z + random.nextInt(3) - 1);
				BlockState state = level.getBlockState(pos);
				if (state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)) level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	private static ChunkPos workshopChunk(int x, int z, long seed) {
		RandomSource random = RandomSource.create(seed + 341873128712L * x + 132897987541L * z);
		return new ChunkPos(x * 8 + random.nextInt(8), z * 8 + random.nextInt(8));
	}

	private static void placeWorkshop(ServerLevel level, BlockPos center) {
		for (var pos : BlockPos.betweenClosed(center.offset(-6, -1, -6), center.offset(6, 6, 6))) {
			BlockState state = level.getBlockState(pos);
			if (pos.getY() == center.getY() - 1) {
				if (!(state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
						|| state.is(Blocks.PACKED_ICE) || state.is(Blocks.SNOW) || state.is(Blocks.STONE))) return;
			} else if (!(state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS))) return;
		}
		var template = level.getServer().getStructureTemplateManager().get(ChristmasMod.id("north_pole_outpost"));
		var origin = center.offset(-6, -1, -6);
		if (template.isEmpty() || !template.get().placeInWorld(level, origin, origin,
				new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), level.getRandom(), Block.UPDATE_ALL)) return;
		level.setAttached(OUTPOSTS, append(level.getAttachedOrElse(OUTPOSTS, List.of()), center));
		ModEntities.ELF.spawn(level, center.offset(-3, 0, -3), EntitySpawnReason.STRUCTURE);
		var tinker = ModEntities.ELF.spawn(level, center.offset(3, 0, -3), EntitySpawnReason.STRUCTURE);
		if (tinker != null) tinker.setTinker(true);
		AdventEntities.NUTCRACKER.spawn(level, center.offset(-3, 0, 3), EntitySpawnReason.STRUCTURE);
		if (level.getBlockEntity(center.offset(4, 0, -4)) instanceof net.minecraft.world.RandomizableContainer loot) {
			loot.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
					ChristmasMod.id("chests/north_pole_outpost")), level.getRandom().nextLong());
		}
	}

	static void pointToWorkshop(ServerPlayer player, ItemStack compass) {
		ServerLevel level = player.level().getServer().overworld();
		var closest = level.getAttachedOrElse(OUTPOSTS, List.of()).stream()
				.min(Comparator.comparingDouble(pos -> pos.distSqr(player.blockPosition())));
		BlockPos target = closest.orElseGet(() -> findWorkshopSite(level, player.blockPosition()));
		if (target == null) {
			compass.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
			player.sendSystemMessage(Component.literal("No workshop nearby. Try a snowier part of the Overworld."), true);
			return;
		}
		compass.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER,
				new net.minecraft.world.item.component.LodestoneTracker(java.util.Optional.of(
						net.minecraft.core.GlobalPos.of(Level.OVERWORLD, target)), false));
		Direction direction = Direction.getApproximateNearest(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
		String name = closest.isPresent() ? "North Pole Outpost" : "Uncharted outpost site";
		player.sendSystemMessage(Component.literal(name + " • " + direction.getName() + " • "
				+ target.getX() + ", " + target.getY() + ", " + target.getZ()), true);
	}

	private static BlockPos findWorkshopSite(ServerLevel level, BlockPos origin) {
		var chunk = ChunkPos.containing(origin);
		int regionX = Math.floorDiv(chunk.x(), 8), regionZ = Math.floorDiv(chunk.z(), 8);
		List<ChunkPos> candidates = new ArrayList<>();
		for (int x = regionX - 6; x <= regionX + 6; x++) {
			for (int z = regionZ - 6; z <= regionZ + 6; z++) {
				candidates.add(workshopChunk(x, z, level.getSeed()));
			}
		}
		candidates.sort(Comparator.comparingInt(chunk::distanceSquared));
		var source = level.getChunkSource();
		for (ChunkPos candidate : candidates) {
			var loaded = source.getChunkNow(candidate.x(), candidate.z());
			if (loaded != null && (loaded.getAttachedOrElse(DECORATED, 0) & 4) != 0) continue;
			int x = candidate.getMiddleBlockX(), z = candidate.getMiddleBlockZ();
			var approx = level.getUncachedBiome(x >> 2, (level.getSeaLevel() + 4) >> 2, z >> 2);
			if (!approx.is(Biomes.SNOWY_PLAINS) && !approx.is(Biomes.ICE_SPIKES)) continue;
			int y = source.getGenerator().getFirstFreeHeight(x, z, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level, source.randomState());
			var biome = level.getUncachedBiome(x >> 2, y >> 2, z >> 2);
			if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES)) return new BlockPos(x, y, z);
		}
		return null;
	}

	public static boolean blizzard(ServerLevel level, BlockPos pos) {
		return AdventSchedule.unlocked(level, 9) && level.dimension().equals(Level.OVERWORLD)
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
		if (day >= 12 && level.getRandom().nextInt(70) == 0) player.spawnAtLocation(level, new ItemStack(AdventContent.STARDUST));
	}

	static boolean prepareSanta(ServerPlayer player, BlockPos plate) {
		ServerLevel level = player.level();
		if (AdventSchedule.day(level.getServer()) < 12 || !level.isDarkOutside() || !hasHearth(level, plate)) {
			player.sendSystemMessage(Component.literal("Set the plate down after dark within 5 blocks of a chimney, fireplace and Cozy tree."), true);
			return false;
		}
		var offerings = level.getAttachedOrElse(OFFERINGS, List.of());
		if (offerings.contains(plate)) return false;
		level.setAttached(OFFERINGS, append(offerings, plate));
		player.sendSystemMessage(Component.literal("Santa’s milk and cookies are ready."), true);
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
			santa.laugh(1.5f);
			var updated = new ArrayList<>(offerings);
			updated.remove(plate);
			level.removeBlock(plate, false);
			level.setAttached(OFFERINGS, List.copyOf(updated));
			player.sendSystemMessage(Component.literal("Santa has arrived! Visit empty-handed to make your Christmas wish."), false);
			player.setAttached(FLYBY, true);
			return;
		}
		if (player.getAttachedOrElse(FLYBY, false) || !level.canSeeSky(player.blockPosition())
				|| !level.getBiome(player.blockPosition()).is(ConventionalBiomeTags.IS_SNOWY) || level.getRandom().nextInt(90) != 0) return;
		BlockPos air = player.blockPosition().offset(-20, 18, 0);
		if (!level.isLoaded(air) || !level.getBlockState(air).isAir()) return;
		var santa = AdventEntities.SANTA.create(level, EntitySpawnReason.EVENT);
		var sleigh = ModEntities.SLEIGH.create(level, EntitySpawnReason.EVENT);
		if (santa == null || sleigh == null) return;
		santa.snapTo(air, -90, 0);
		sleigh.snapTo(air, -90, 0);
		sleigh.setNoGravity(true);
		if (level.addFreshEntity(sleigh) && level.addFreshEntity(santa) && santa.startRiding(sleigh, true, true)) {
			santa.startFlyby();
			player.setAttached(FLYBY, true);
		} else {
			santa.discard();
			sleigh.discard();
		}
	}
}
