package net.christmasmc.christmas.advent;

import java.util.List;

import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.entity.ElfEntity;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModItems;
import net.christmasmc.christmas.registry.ModSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public final class AdventEvents {
	private static final AttachmentType<Integer> NAUGHTY = AttachmentRegistry.<Integer>builder()
			.persistent(Codec.intRange(0, 100)).copyOnDeath().initializer(() -> 0).buildAndRegister(ChristmasMod.id("naughtiness"));
	private static final AttachmentType<Long> ELF_TASK = AttachmentRegistry.<Long>builder()
			.persistent(Codec.LONG).copyOnDeath().buildAndRegister(ChristmasMod.id("elf_task_dawn"));
	private static final AttachmentType<Long> NEXT_AMBUSH = AttachmentRegistry.<Long>builder()
			.persistent(Codec.LONG).copyOnDeath().buildAndRegister(ChristmasMod.id("next_ambush"));
	private static final AttachmentType<Boolean> REX_SEEN = AttachmentRegistry.<Boolean>builder()
			.persistent(Codec.BOOL).copyOnDeath().buildAndRegister(ChristmasMod.id("krampus_rex_encounter"));

	private AdventEvents() {}

	public static void give(Player player, ItemStack reward) {
		if (!player.getInventory().add(reward)) player.drop(reward, false, Prediction.SERVER_ONLY);
	}

	public static int naughtiness(ServerPlayer player) { return player.getAttachedOrElse(NAUGHTY, 0); }
	public static void clearReputation(ServerPlayer player) {
		if (naughtiness(player) > 0) turnedNice(player);
		player.removeAttached(NAUGHTY);
	}

	/** A New Leaf: the climb back to zero only counts after reaching 25. */
	private static void turnedNice(ServerPlayer player) {
		if (AdventSchedule.earned(player, "new_leaf", "naughty")) AdventSchedule.progress(player, "new_leaf", "nice");
	}

	public static void reputation(ServerPlayer player, int change) {
		if (!AdventSchedule.unlocked(player.level(), 5)) return;
		int previous = naughtiness(player);
		int next = Math.clamp(previous + change, 0, 100);
		if (next == previous) return;
		player.setAttached(NAUGHTY, next);
		if (next >= 25) AdventSchedule.progress(player, "new_leaf", "naughty");
		else if (next == 0) turnedNice(player);
		player.sendSystemMessage(Component.literal("Naughtiness " + next + "/100"), true);
	}

	public static void initialize() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.isSpectator()) return InteractionResult.PASS;
			if (player instanceof ServerPlayer serverPlayer) return useBlock(serverPlayer, hand, hit);
			// Send the icing interaction without predicting the block's normal right-click action.
			return level.isClientSide() && player.mayBuild()
					&& canApplyIcing(player.getItemInHand(hand), level.getBlockState(hit.getBlockPos()))
					? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer rider && entity instanceof ReindeerEntity deer
					&& deer.isRedNosed() && !player.isSpectator()) {
				AdventSchedule.progress(rider, "rudolphs_lineage", "discover");
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (blockEntity instanceof PresentBlockEntity present && !present.canOpen(player)) {
				if (present.sealed()) player.sendSystemMessage(AdventSchedule.opensOn(present.unlockDay()));
				else if (player instanceof ServerPlayer thief) reputation(thief, 4);
				return false;
			}
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer miner && state.is(AdventContent.PEPPERMINT_ORE)
					&& !player.isCreative() && player.hasCorrectToolForDrops(state)) {
				AdventSchedule.progress(miner, "sweet_tooth", "mine");
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && taken > 0 && source.getEntity() instanceof ServerPlayer attacker) {
				if (entity.getType() == net.christmasmc.christmas.registry.ModEntities.ELF || entity instanceof ReindeerEntity) {
					reputation(attacker, 2);
				}
				if (source.getDirectEntity() == attacker && attacker.isSprinting() && attacker.getItemBySlot(EquipmentSlot.HEAD).is(AdventContent.ANTLER_CROWN)) {
					entity.knockback(1.1, attacker.getX() - entity.getX(), attacker.getZ() - entity.getZ(), source, taken);
				}
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof KrampusEntity && entity.entityTags().contains("christmas.ambush")
					&& source.getEntity() instanceof ServerPlayer survivor) {
				AdventSchedule.progress(survivor, "on_the_naughty_list", "survive");
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 0) return;
			int day = AdventSchedule.day(server);
			for (var player : server.getPlayerList().getPlayers()) {
				if (!player.isSpectator()) tickPlayer(player, day);
			}
		});
	}

	static InteractionResult useBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
		ServerLevel level = player.level();
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		ItemStack held = player.getItemInHand(hand);
		int day = AdventSchedule.day(level.getServer());

		if (canApplyIcing(held, state)) {
			if (level.mayInteract(player, pos) && player.mayBuild()) {
				BlockState frosted = state.cycle(AdventDecor.ICING);
				level.setBlockAndUpdate(pos, frosted);
				if (state.getBlock() instanceof AdventDecor.FrostedDoor) {
					BlockPos other = state.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
					if (level.getBlockState(other).is(state.getBlock()))
						level.setBlockAndUpdate(other, level.getBlockState(other).setValue(AdventDecor.ICING, frosted.getValue(AdventDecor.ICING)));
				}
				AdventSchedule.progress(player, "sugarcoated_fortress", "frost");
				return InteractionResult.SUCCESS;
			}
		}
		if (state.is(AdventContent.WORKBENCH) && AdventSchedule.open(day, 2)) {
			AdventSchedule.progress(player, "north_pole_economy", "bench");
		}
		if (held.is(AdventContent.NUTCRACKER_KIT) || held.is(AdventContent.GINGERBREAD_GOLEM_KIT)) {
			BlockPos target = pos.relative(hit.getDirection());
			if (!player.mayBuild() || !level.mayInteract(player, target) || !level.getBlockState(target).isAir()) return InteractionResult.FAIL;
			var type = held.is(AdventContent.NUTCRACKER_KIT) ? AdventEntities.NUTCRACKER : AdventEntities.GINGERBREAD_GOLEM;
			if (type.spawn(level, target, EntitySpawnReason.TRIGGERED) != null) {
				held.consume(1, player);
				if (type == AdventEntities.NUTCRACKER && AdventWorld.blizzard(level, target))
					AdventSchedule.progress(player, "march_of_the_nutcrackers", "summon");
				if (type == AdventEntities.GINGERBREAD_GOLEM) AdventSchedule.progress(player, "gingerbread_guardian", "build");
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.PASS;
	}

	private static boolean canApplyIcing(ItemStack held, BlockState state) {
		return held.is(AdventContent.PIPING_BAG) && state.hasProperty(AdventDecor.ICING);
	}

	public static boolean elfTrade(ElfEntity elf, ServerPlayer player, ItemStack held, boolean tinker, int experience) {
		if (held.is(ModItems.GINGERBREAD_COOKIE) && held.getCount() >= 4) {
			long day = Math.floorDiv(player.level().getOverworldClockTime(), 24_000);
			if (day <= player.getAttachedOrElse(ELF_TASK, Long.MIN_VALUE)) {
				player.sendSystemMessage(Component.literal("Your next Elf delivery opens at dawn."), true);
				return false;
			}
			player.setAttached(ELF_TASK, day);
			held.consume(4, player);
			give(player, new ItemStack(AdventContent.WORKSHOP_COIN, 4));
		} else if (held.is(AdventContent.WORKSHOP_COIN)) {
			int day = AdventSchedule.day(player.level().getServer());
			int tier = experience >= 12 ? 3 : experience >= 5 ? 2 : 1;
			ItemStack offer = tinker ? tinkerOffer(day, tier) : new ItemStack(tier == 1 ? AdventContent.WINTER_SPICE : AdventContent.SPICED_COCOA, tier == 1 ? 2 : 1);
			int cost = tier + 1;
			if (held.getCount() < cost) {
				player.sendSystemMessage(Component.literal((tinker ? "Tinker Elf" : "Baker Elf") + " • Level " + tier
						+ " • " + cost + " Workshop Coins").append(" for ").append(offer.getHoverName()), true);
				return false;
			}
			held.consume(cost, player);
			give(player, offer);
			reputation(player, -2);
		} else return false;
		elf.playSound(ModSounds.JINGLE, 1, 1);
		return true;
	}

	private static ItemStack tinkerOffer(int day, int tier) {
		if (AdventSchedule.open(day, 6) && tier >= 3) return new ItemStack(AdventContent.STARDUST);
		if (AdventSchedule.open(day, 4) && tier >= 2) return new ItemStack(AdventContent.CRYO_INGOT);
		if (AdventSchedule.open(day, 4)) return new ItemStack(AdventContent.REINDEER_HARNESS);
		return new ItemStack(AdventContent.PEPPERMINT_SHARD, 2);
	}

	static boolean cozyTree(ServerLevel level, BlockPos origin, int radius) {
		boolean lights = false, ornament = false, decoration = false, spruce = false;
		for (var pos : BlockPos.betweenClosed(origin.offset(-radius, -3, -radius), origin.offset(radius, 5, radius))) {
			if (!level.isLoaded(pos)) continue;
			var state = level.getBlockState(pos);
			if (state.is(ModBlocks.CHRISTMAS_TREE) && net.christmasmc.christmas.block.ChristmasTreeBlock.decorated(state)) return true;
			lights |= state.is(ModBlocks.FAIRY_LIGHTS);
			ornament |= ModBlocks.ORNAMENTS.contains(state.getBlock());
			decoration |= state.is(AdventContent.WREATH) || state.is(AdventContent.TOPPER);
			spruce |= state.is(net.minecraft.world.level.block.Blocks.SPRUCE_LEAVES);
			if (lights && ornament && decoration && spruce) return true;
		}
		return false;
	}

	public static boolean cryoSet(net.minecraft.world.entity.LivingEntity entity) {
		return entity.getItemBySlot(EquipmentSlot.HEAD).is(AdventContent.CRYO_HELMET)
				&& entity.getItemBySlot(EquipmentSlot.CHEST).is(AdventContent.CRYO_CHESTPLATE)
				&& entity.getItemBySlot(EquipmentSlot.LEGS).is(AdventContent.CRYO_LEGGINGS)
				&& entity.getItemBySlot(EquipmentSlot.FEET).is(AdventContent.CRYO_BOOTS);
	}

	private static void tickPlayer(ServerPlayer player, int day) {
		ServerLevel level = player.level();
		if (AdventSchedule.open(day, 2) && cozyTree(level, player.blockPosition(), 5)) {
			player.addEffect(new MobEffectInstance(AdventContent.COZY, 65, 0, true, false));
			AdventSchedule.progress(player, "o_christmas_tree", "cozy");
		}
		if (AdventSchedule.open(day, 2) && player.getInventory().countItem(AdventContent.WORKSHOP_COIN) >= 16)
			AdventSchedule.progress(player, "north_pole_economy", "coins");
		if (AdventSchedule.open(day, 3) && player.getItemBySlot(EquipmentSlot.HEAD).is(AdventContent.ANTLER_CROWN)
				&& (level.getBlockState(player.getOnPos()).is(BlockTags.SNOW) || level.getBlockState(player.blockPosition()).is(BlockTags.SNOW)))
			player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false));
		if (AdventSchedule.open(day, 4) && player.onGround() && player.getItemBySlot(EquipmentSlot.FEET).is(AdventContent.CRYO_BOOTS))
			AdventTools.freezeWater(level, player.blockPosition().below(), 2, true);
		if (AdventSchedule.open(day, 5) && naughtiness(player) >= 25 && level.isDarkOutside() && level.getGameTime() >= player.getAttachedOrElse(NEXT_AMBUSH, 0L)) {
			boolean rex = AdventSchedule.open(day, AdventSchedule.LAST_DAY) && naughtiness(player) >= 65 && !player.getAttachedOrElse(REX_SEEN, false);
			var type = rex ? AdventEntities.REX : net.christmasmc.christmas.registry.ModEntities.KRAMPUS;
			player.setAttached(NEXT_AMBUSH, level.getGameTime() + 20 * 180);
			if (level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
				var spot = AdventWorld.spawnSpot(level, player.blockPosition().offset(9, 0, 0));
				if (spot != null && type.spawn(level, spot, EntitySpawnReason.TRIGGERED) instanceof KrampusEntity krampus) {
					krampus.addTag("christmas.ambush");
					krampus.setTarget(player);
					if (rex) player.setAttached(REX_SEEN, true);
				}
			}
		}
		if (AdventSchedule.open(day, AdventSchedule.LAST_DAY)) {
			if (player.getItemBySlot(EquipmentSlot.HEAD).is(AdventContent.SANTA_HAT)
					&& player.getItemBySlot(EquipmentSlot.CHEST).is(AdventContent.SANTA_COAT)) {
				player.addEffect(new MobEffectInstance(MobEffects.LUCK, 65, 0, true, false));
				AdventSchedule.progress(player, "dressed_as_santa", "outfit");
				player.addEffect(new MobEffectInstance(AdventContent.COZY, 65, 0, true, false));
				if (AdventWorld.blizzard(level, player.blockPosition()))
					player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 250, 0, true, false));
			}
			List<String> days = List.of("sweet_tooth", "sugarcoated_fortress", "o_christmas_tree", "north_pole_economy",
					"signed_sealed_delivered", "rudolphs_lineage", "dasher_and_dancer", "cryo_crafted", "march_of_the_nutcrackers",
					"on_the_naughty_list", "secret_of_the_north", "up_on_the_housetop", "believe");
			if (days.stream().allMatch(id -> AdventSchedule.earned(player, id)))
				AdventSchedule.progress(player, "christmas_miracle", "complete");
			if (!AdventSchedule.earned(player, "spirit_of_christmas") && AdventSchedule.mastered(player, "spirit_of_christmas"))
				AdventSchedule.progress(player, "spirit_of_christmas", "master");
		}
	}
}
