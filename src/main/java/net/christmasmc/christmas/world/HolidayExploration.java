package net.christmasmc.christmas.world;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventWorld;
import net.christmasmc.christmas.block.OrnamentBlock;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.entity.ElfEntity;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModEntities;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModSounds;

public final class HolidayExploration {
	public static final String STRANDED_REINDEER = "christmas.stranded_reindeer";
	private static final String CHALLENGER = "christmas.hideout_krampus";
	private static final String CHALLENGED = "christmas.hideout_challenged";
	private static final String LIT_TREE = "christmas.lit_tree";
	private static final String SACK_ROUTE = "lost_sack";
	private static final String POST_ROUTE = "post";
	private static final int TREE_DAY = 2;
	private static final int POST_DAY = 2;
	private static final int RESCUE_DAY = 3;
	static final int SLEIGH_DAY = 4;
	private static final int KRAMPUS_DAY = 5;
	private static final int OUTPOST_DAY = 6;
	private static final int SEARCH_RADIUS = 16;
	private static final int DELIVERY_RADIUS = 96;
	private static final TagKey<Structure> POST_OFFICES = structure("post_offices");
	private static final List<Ornament> ORNAMENTS = List.of(
			new Ornament("red", ModBlocks.RED_ORNAMENT),
			new Ornament("green", ModBlocks.GREEN_ORNAMENT),
			new Ornament("blue", ModBlocks.BLUE_ORNAMENT),
			new Ornament("gold", ModBlocks.GOLD_ORNAMENT));

	private record Ornament(String color, Block block) {
	}

	private record Route(BlockPos destination, BlockPos departure) {
		void write(ItemStack stack, String kind) {
			CompoundTag tag = new CompoundTag();
			tag.putString("holiday_route", kind);
			tag.putLong("destination", destination.asLong());
			tag.putLong("departure", departure.asLong());
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		}

		static @Nullable Route read(ItemStack stack, String kind) {
			CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (!tag.getStringOr("holiday_route", "").equals(kind)) {
				return null;
			}
			return tag.getLong("destination").flatMap(destination -> tag.getLong("departure")
					.map(departure -> new Route(BlockPos.of(destination), BlockPos.of(departure)))).orElse(null);
		}
	}

	private HolidayExploration() {
	}

	// The template stores one marker per resident. Consume it only after a successful
	// spawn, so revisiting a site or crossing midnight in a loaded chunk both work.
	public static void activateNearby(ServerLevel level, ServerPlayer player) {
		int day = AdventSchedule.day(level.getServer());
		for (Marker marker : level.getEntities(EntityTypes.MARKER, player.getBoundingBox().inflate(32), Marker::isAlive)) {
			var tags = marker.entityTags();
			if (tags.contains("christmas.outpost")) {
				AdventWorld.rememberOutpost(level, marker.blockPosition());
				marker.discard();
			} else if (AdventSchedule.open(day, POST_DAY) && tags.contains("christmas.village_elf")) {
				spawnResident(level, marker, ModEntities.ELF);
			} else if (AdventSchedule.open(day, RESCUE_DAY) && tags.contains("christmas.rescue_spawn")) {
				spawnResident(level, marker, ModEntities.REINDEER);
			} else if (AdventSchedule.open(day, OUTPOST_DAY)) {
				if (tags.contains("christmas.outpost_guard")) {
					spawnResident(level, marker, AdventEntities.NUTCRACKER);
				} else if (tags.contains("christmas.outpost_baker") || tags.contains("christmas.outpost_tinker")) {
					spawnResident(level, marker, ModEntities.ELF);
				}
			}
		}
	}

	private static void spawnResident(ServerLevel level, Marker marker, EntityType<? extends Mob> type) {
		BlockPos pos = marker.blockPosition();
		if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
				|| !level.noCollision(type.getSpawnAABB(Vec3.atBottomCenterOf(pos)))) return;
		Mob mob = type.create(level, null, pos, EntitySpawnReason.STRUCTURE, false, false);
		if (mob == null) return;
		mob.setPersistenceRequired();
		if (mob instanceof ReindeerEntity) mob.addTag(STRANDED_REINDEER);
		if (mob instanceof ElfEntity elf && !marker.entityTags().contains("christmas.village_elf")) {
			elf.setTinker(marker.entityTags().contains("christmas.outpost_tinker"));
		}
		if (level.addFreshEntity(mob)) marker.discard();
	}

	private static InteractionResult locked(ServerPlayer player, int day) {
		player.sendSystemMessage(AdventSchedule.opensOn(day));
		return InteractionResult.SUCCESS_SERVER;
	}

	public static void initialize() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel server) || player.isCreative()) return true;
			if (state.is(Blocks.BARREL) && markerAt(server, pos, "lost_sack") != null) return false;
			return !state.is(Blocks.BELL) || (markerAt(server, pos, "tree") == null && markerAt(server, pos, "challenge") == null);
		});

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel server)
					|| player.isSpectator()) {
				return InteractionResult.PASS;
			}
			BlockPos pos = hit.getBlockPos();
			var state = level.getBlockState(pos);
			ItemStack held = player.getItemInHand(hand);
			if (state.is(Blocks.BARREL) && markerAt(server, pos, "lost_sack") != null) {
				if (!AdventSchedule.unlocked(server, SLEIGH_DAY)) return locked(serverPlayer, SLEIGH_DAY);
				return recoverSack(serverPlayer, held, pos);
			}
			if (state.is(Blocks.BELL)) {
				Marker tree = markerAt(server, pos, "tree");
				if (tree != null) {
					if (!AdventSchedule.unlocked(server, TREE_DAY)) return locked(serverPlayer, TREE_DAY);
					return decorateTree(server, serverPlayer, tree, held);
				}
				Marker challenge = markerAt(server, pos, "challenge");
				if (challenge != null) {
					boolean rex = challenge.entityTags().contains("christmas.rex_arena");
					int day = rex ? AdventSchedule.LAST_DAY : KRAMPUS_DAY;
					if (!AdventSchedule.unlocked(server, day)) return locked(serverPlayer, day);
					return challengeKrampus(server, serverPlayer, challenge, rex);
				}
			}
			return InteractionResult.PASS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack held = player.getItemInHand(hand);
			if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel server
					&& !player.isSpectator() && entity instanceof Villager && held.is(ModItems.CHRISTMAS_PARCEL)) {
				return deliverParcel(server, serverPlayer, entity.blockPosition(), held);
			}
			return InteractionResult.PASS;
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof KrampusEntity krampus && krampus.level() instanceof ServerLevel level
					&& krampus.entityTags().contains(CHALLENGER) && krampus.getKillCredit() instanceof ServerPlayer winner) {
				AdventSchedule.progress(winner, "stolen_back", "reclaim");
				ItemStack gift = new ItemStack(ModBlocks.RED_PRESENT);
				gift.set(DataComponents.CUSTOM_NAME, name("stolen_present"));
				gift.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
						List.of(new ItemStack(ModItems.GINGERBREAD_COOKIE, 8), new ItemStack(ModItems.HOT_COCOA),
								new ItemStack(ModBlocks.GOLD_ORNAMENT, 2))));
				krampus.spawnAtLocation(level, gift);
			}
		});
	}

	public static InteractionResult talkToElf(ServerLevel level, ServerPlayer player, ElfEntity elf, ItemStack held) {
		if (player.isSpectator() || level.dimension() != Level.OVERWORLD) {
			return InteractionResult.PASS;
		}
		if ((held.is(Items.MAP) || held.is(ModItems.LOST_SACK)) && !AdventSchedule.unlocked(level, SLEIGH_DAY)) {
			return locked(player, SLEIGH_DAY);
		}
		if ((held.is(Items.COMPASS) || held.is(Items.CARROT)) && !AdventSchedule.unlocked(level, RESCUE_DAY)) {
			return locked(player, RESCUE_DAY);
		}
		if (held.is(ModItems.LOST_SACK)) {
			held.shrink(1);
			give(player, new ItemStack(ModItems.SLEIGH_BELL));
			AdventSchedule.progress(player, "lost_and_found", "return");
			elf.playSound(ModSounds.JINGLE, 1.0f, 1.0f);
			return tell(player, "sack_returned");
		}
		if (held.is(ModItems.CHRISTMAS_PARCEL)) {
			return deliverParcel(level, player, elf.blockPosition(), held);
		}
		if (held.is(Items.MAP)) {
			return giveLandmarkMap(level, player, elf.blockPosition(), "sleigh_wreck", SACK_ROUTE, held);
		}
		if (held.is(Items.COMPASS)) {
			return giveLandmarkMap(level, player, elf.blockPosition(), "reindeer_rescue", "", ItemStack.EMPTY);
		}
		if (held.is(Items.PAPER)) {
			if (!AdventSchedule.unlocked(level, POST_DAY)) return locked(player, POST_DAY);
			BlockPos departure = elf.blockPosition();
			BlockPos target = nextPostOffice(level, departure, departure, departure);
			if (target == null) {
				return tell(player, "no_post_office");
			}
			held.consume(1, player);
			sendParcel(level, player, target, departure);
			return tell(player, "parcel_issued", target.getX(), target.getZ());
		}
		if (held.is(Items.CARROT)) {
			return finishRescue(level, player, elf);
		}
		if (held.isEmpty()) {
			return tell(player, "elf_help");
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult giveLandmarkMap(ServerLevel level, ServerPlayer player, BlockPos origin,
			String landmark, String kind, ItemStack payment) {
		var target = level.findNearestMapStructure(structure(landmark), origin, SEARCH_RADIUS, false);
		if (target == null) {
			return tell(player, "no_landmark");
		}
		ItemStack map = explorerMap(level, target, landmark);
		if (!kind.isEmpty()) {
			new Route(target, origin).write(map, kind);
		}
		payment.consume(1, player);
		give(player, map);
		return tell(player, landmark + "_hint", target.getX(), target.getZ());
	}

	private static InteractionResult recoverSack(ServerPlayer player, ItemStack held, BlockPos pos) {
		Route route = Route.read(held, SACK_ROUTE);
		if (!held.is(Items.FILLED_MAP) || route == null || !within(route.destination(), pos, 32)) {
			return tell(player, "sack_needs_map");
		}
		held.shrink(1);
		give(player, new ItemStack(ModItems.LOST_SACK));
		return tell(player, "sack_recovered");
	}

	private static InteractionResult finishRescue(ServerLevel level, ServerPlayer player, ElfEntity elf) {
		var deer = level.getEntities(ModEntities.REINDEER, elf.getBoundingBox().inflate(10),
				reindeer -> reindeer.entityTags().contains(STRANDED_REINDEER) && (!reindeer.isTamed()
						|| (reindeer.getOwnerReference() != null && reindeer.getOwnerReference().getUUID().equals(player.getUUID()))));
		if (deer.isEmpty()) {
			return tell(player, "bring_reindeer");
		}
		deer.getFirst().removeTag(STRANDED_REINDEER);
		give(player, new ItemStack(ModItems.FESTIVE_HARNESS));
		AdventSchedule.progress(player, "home_for_the_holidays", "rescue");
		elf.playSound(ModSounds.JINGLE, 1.0f, 1.0f);
		return tell(player, "reindeer_returned");
	}

	private static InteractionResult deliverParcel(ServerLevel level, ServerPlayer player, BlockPos recipient, ItemStack held) {
		if (!AdventSchedule.unlocked(level, POST_DAY)) return locked(player, POST_DAY);
		Route route = Route.read(held, POST_ROUTE);
		if (route == null || level.dimension() != Level.OVERWORLD) {
			return tell(player, "parcel_unaddressed");
		}
		if (!within(route.destination(), recipient, DELIVERY_RADIUS)) {
			return tell(player, "parcel_wrong_village", route.destination().getX(), route.destination().getZ());
		}
		BlockPos next = nextPostOffice(level, route.destination(), recipient, route.departure());
		held.shrink(1);
		give(player, new ItemStack(Items.EMERALD, 3));
		give(player, new ItemStack(ModItems.GINGERBREAD_COOKIE, 4));
		AdventSchedule.progress(player, "special_delivery", "deliver");
		if (next == null) {
			return tell(player, "parcel_last_stop");
		}
		sendParcel(level, player, next, route.destination());
		return tell(player, "parcel_next_stop", next.getX(), next.getZ());
	}

	private static @Nullable BlockPos nextPostOffice(ServerLevel level, BlockPos center, BlockPos recipient, BlockPos previous) {
		BlockPos nearest = null;
		long best = Long.MAX_VALUE;
		for (BlockPos probe : List.of(center, center.east(384), center.west(384), center.north(384), center.south(384))) {
			BlockPos candidate = level.findNearestMapStructure(POST_OFFICES, probe, SEARCH_RADIUS, false);
			if (candidate == null || within(candidate, recipient, DELIVERY_RADIUS)
					|| within(candidate, center, 128) || within(candidate, previous, 128)) {
				continue;
			}
			long distance = horizontalDistance(candidate, center);
			if (distance < best) {
				best = distance;
				nearest = candidate;
			}
		}
		return nearest;
	}

	private static void sendParcel(ServerLevel level, ServerPlayer player, BlockPos target, BlockPos departure) {
		ItemStack parcel = new ItemStack(ModItems.CHRISTMAS_PARCEL);
		parcel.set(DataComponents.CUSTOM_NAME, name("addressed_parcel", target.getX(), target.getZ()));
		new Route(target, departure).write(parcel, POST_ROUTE);
		give(player, parcel);
		give(player, explorerMap(level, target, "post"));
	}

	private static ItemStack explorerMap(ServerLevel level, BlockPos target, String landmark) {
		ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 2, true, true);
		MapItem.renderBiomePreviewMap(level, map);
		MapItemSavedData.addTargetDecoration(map, target, "holiday_destination", MapDecorationTypes.RED_X);
		map.set(DataComponents.CUSTOM_NAME, name(landmark + "_map"));
		return map;
	}

	private static InteractionResult decorateTree(ServerLevel level, ServerPlayer player, Marker tree, ItemStack held) {
		if (tree.entityTags().contains(LIT_TREE)) {
			return tell(player, "tree_already_lit");
		}
		Ornament selected = ORNAMENTS.stream().filter(ornament -> held.is(ornament.block().asItem())).findFirst().orElse(null);
		if (selected != null) {
			Marker socket = nearestMarker(level, tree.blockPosition(), 12, "socket_" + selected.color());
			if (socket == null || !level.getBlockState(socket.blockPosition()).isAir()
					|| !level.getBlockState(socket.blockPosition().above()).is(Blocks.SPRUCE_LOG)) {
				return tell(player, "tree_socket_occupied");
			}
			if (level.setBlockAndUpdate(socket.blockPosition(), selected.block().defaultBlockState()
					.setValue(OrnamentBlock.HANGING, true))) {
				held.consume(1, player);
			}
		}
		int remaining = 0;
		for (Ornament ornament : ORNAMENTS) {
			Marker socket = nearestMarker(level, tree.blockPosition(), 12, "socket_" + ornament.color());
			if (socket == null || !level.getBlockState(socket.blockPosition()).is(ornament.block())) {
				remaining++;
			}
		}
		if (remaining != 0) {
			return tell(player, "tree_needs_ornaments", remaining);
		}
		Marker star = nearestMarker(level, tree.blockPosition(), 12, "tree_star");
		Marker gift = nearestMarker(level, tree.blockPosition(), 12, "tree_gift");
		if (star == null || gift == null || !level.getBlockState(star.blockPosition()).is(Blocks.REDSTONE_LAMP)
				|| !level.getBlockState(gift.blockPosition()).isAir()) {
			return tell(player, "tree_clear_space");
		}
		level.setBlockAndUpdate(star.blockPosition(), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
		level.setBlockAndUpdate(gift.blockPosition(), ModBlocks.GREEN_PRESENT.defaultBlockState());
		if (level.getBlockEntity(gift.blockPosition()) instanceof PresentBlockEntity present) {
			present.setItem(0, new ItemStack(ModItems.CANDY_CANE, 6));
			present.setItem(1, new ItemStack(ModItems.HOT_COCOA));
			present.setItem(2, new ItemStack(ModBlocks.FAIRY_LIGHTS, 4));
		}
		tree.addTag(LIT_TREE);
		ring(level, tree.blockPosition());
		AdventSchedule.progress(player, "light_up_the_village", "light");
		return tell(player, "tree_lit");
	}

	private static InteractionResult challengeKrampus(ServerLevel level, ServerPlayer player, Marker bell, boolean rex) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return tell(player, "hideout_peaceful");
		}
		if (bell.entityTags().contains(CHALLENGED)) {
			return tell(player, "hideout_active");
		}
		Marker spawn = nearestMarker(level, bell.blockPosition(), 18, rex ? "rex_spawn" : "krampus_spawn");
		if (spawn == null) {
			return tell(player, "hideout_blocked");
		}
		var type = rex ? AdventEntities.REX : ModEntities.KRAMPUS;
		KrampusEntity krampus = type.create(level, EntitySpawnReason.TRIGGERED);
		if (krampus == null) {
			return tell(player, "hideout_blocked");
		}
		Vec3 position = Vec3.atBottomCenterOf(spawn.blockPosition());
		krampus.snapTo(position.x, position.y, position.z, bell.getYRot(), 0.0f);
		if (!level.noCollision(krampus)) {
			return tell(player, "hideout_blocked");
		}
		if (!rex) krampus.addTag(CHALLENGER);
		krampus.setPersistenceRequired();
		if (!level.addFreshEntity(krampus)) {
			return tell(player, "hideout_blocked");
		}
		bell.addTag(CHALLENGED);
		krampus.setTarget(player);
		ring(level, bell.blockPosition());
		return tell(player, rex ? "arena_challenged" : "hideout_challenged");
	}

	private static void ring(ServerLevel level, BlockPos pos) {
		if (level.getBlockState(pos).getBlock() instanceof BellBlock bell) {
			bell.attemptToRing(null, level, pos, null);
		}
	}

	private static TagKey<Structure> structure(String id) {
		return TagKey.create(Registries.STRUCTURE, ChristmasMod.id(id));
	}

	private static long horizontalDistance(BlockPos first, BlockPos second) {
		long x = (long) first.getX() - second.getX();
		long z = (long) first.getZ() - second.getZ();
		return x * x + z * z;
	}

	private static boolean within(BlockPos first, BlockPos second, int radius) {
		return horizontalDistance(first, second) <= (long) radius * radius;
	}

	private static @Nullable Marker markerAt(ServerLevel level, BlockPos pos, String tag) {
		return nearestMarker(level, pos, 0, tag);
	}

	static @Nullable Marker nearestMarker(ServerLevel level, BlockPos origin, int radius, String tag) {
		Marker nearest = null;
		double distance = Double.MAX_VALUE;
		for (Marker marker : level.getEntities(EntityTypes.MARKER, new AABB(origin).inflate(radius + 0.01),
				entity -> entity.entityTags().contains("christmas." + tag)
						&& (radius != 0 || entity.blockPosition().equals(origin)))) {
			double candidate = marker.blockPosition().distSqr(origin);
			if (candidate < distance) {
				distance = candidate;
				nearest = marker;
			}
		}
		return nearest;
	}

	static void give(ServerPlayer player, ItemStack item) {
		if (!player.getInventory().add(item)) {
			player.drop(item, false, Prediction.SERVER_ONLY);
		}
	}

	static Component name(String key, Object... args) {
		return Component.translatable("exploration.xmasjolly26." + key, args);
	}

	private static InteractionResult tell(ServerPlayer player, String key, Object... args) {
		player.sendSystemMessage(name(key, args));
		return InteractionResult.SUCCESS_SERVER;
	}
}
