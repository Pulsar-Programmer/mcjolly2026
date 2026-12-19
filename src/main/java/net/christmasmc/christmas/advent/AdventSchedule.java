package net.christmasmc.christmas.advent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.registry.ModSounds;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class AdventSchedule extends SavedData {
	public static final int LAST_DAY = 7;
	/** The default opening: December 19 at 10:00. Servers can move it in config/xmasjolly26.properties. */
	public static final int START_DAY = 19;
	public static final int START_HOUR = 10;
	private static final int AUTO = -1;
	private static volatile AdventSettings settings = AdventSettings.defaults();
	private static final Map<String, Integer> ITEMS = new HashMap<>();
	private static final Map<String, Integer> ADVANCEMENTS = new HashMap<>();
	private static final String[] TITLES = new String[LAST_DAY + 1];
	private static final SavedDataType<AdventSchedule> DATA = new SavedDataType<>(ChristmasMod.id("advent_schedule"),
			() -> new AdventSchedule(AUTO), Codec.intRange(AUTO, LAST_DAY).fieldOf("override").codec()
					.xmap(AdventSchedule::new, state -> state.override), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
	public static final AdventDayTrigger DAY_TRIGGER = new AdventDayTrigger();

	private int override;
	private int lastDay = -1;

	static {
		try (var stream = AdventSchedule.class.getResourceAsStream("/assets/xmasjolly26/advent_calendar.json");
				var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			var days = JsonParser.parseReader(reader).getAsJsonArray();
			if (days.size() != LAST_DAY) throw new IllegalStateException("Expected " + LAST_DAY + " Advent days");
			for (int day = 1; day <= LAST_DAY; day++) {
				var row = days.get(day - 1).getAsJsonObject();
				TITLES[day] = row.get("title").getAsString();
				for (String item : row.get("items").getAsString().split(" ")) ITEMS.put(item, day);
				for (String advancement : row.get("advancements").getAsString().split(" ")) ADVANCEMENTS.put(advancement, day);
			}
		} catch (Exception error) {
			throw new IllegalStateException("Could not read Advent calendar", error);
		}
	}

	private AdventSchedule(int override) {
		this.override = override;
	}

	private static AdventSchedule state(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(DATA);
	}

	/** The schedule the server loaded from its config file. */
	public static AdventSettings settings() {
		return settings;
	}

	/** Replaces the loaded schedule until the next server start. Game tests use this. */
	public static void configure(AdventSettings replacement) {
		settings = java.util.Objects.requireNonNull(replacement);
	}

	/** The day on a date under the default December 19 schedule for that year. */
	public static int dayForDate(LocalDate date, int year) {
		return AdventSettings.forYear(year).dayAt(date.atTime(java.time.LocalTime.MAX));
	}

	public static int dayForDateTime(LocalDateTime dateTime, int year) {
		return AdventSettings.forYear(year).dayAt(dateTime);
	}

	/** The active day: an operator's /christmas day override if one is saved, otherwise the configured schedule. */
	public static int day(MinecraftServer server) {
		var schedule = state(server);
		if (schedule.override != AUTO) return schedule.override;
		return settings.today();
	}

	public static boolean unlocked(Level level, int minimumDay) {
		return minimumDay <= 0 || !(level instanceof ServerLevel serverLevel) || day(serverLevel.getServer()) >= minimumDay;
	}

	public static String title(int day) { return TITLES[day]; }

	public static Component opensOn(int day) {
		return Component.translatable("exploration.xmasjolly26.locked", settings.dateLabel(day), title(day));
	}

	public static int itemDay(Identifier id) {
		if (!id.getNamespace().equals(ChristmasMod.MOD_ID)) return 0;
		String path = id.getPath();
		// Recoloring unlocks with the output ornament.
		return ITEMS.getOrDefault(path.startsWith("recolor/") ? path.substring("recolor/".length()) : path, 0);
	}

	public static int advancementDay(Identifier id) {
		return id.getNamespace().equals(ChristmasMod.MOD_ID) ? ADVANCEMENTS.getOrDefault(id.getPath(), 0) : 0;
	}

	public static boolean recipeUnlocked(Level level, RecipeHolder<?> recipe) {
		return unlocked(level, itemDay(recipe.id().identifier()));
	}

	public static void progress(ServerPlayer player, String advancement, String criterion) {
		var holder = player.level().getServer().getAdvancements().get(ChristmasMod.id(advancement));
		if (holder != null) player.getAdvancements().award(holder, criterion);
	}

	public static boolean earned(ServerPlayer player, String advancement) {
		var holder = player.level().getServer().getAdvancements().get(ChristmasMod.id(advancement));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	public static boolean earned(ServerPlayer player, String advancement, String criterion) {
		var holder = player.level().getServer().getAdvancements().get(ChristmasMod.id(advancement));
		if (holder == null) return false;
		var progress = player.getAdvancements().getOrStartProgress(holder).getCriterion(criterion);
		return progress != null && progress.isDone();
	}

	/** True once the player holds every other advancement in the mod's tab. */
	public static boolean mastered(ServerPlayer player, String capstone) {
		var tracker = player.getAdvancements();
		for (var holder : player.level().getServer().getAdvancements().getAllAdvancements()) {
			var id = holder.id();
			if (!id.getNamespace().equals(ChristmasMod.MOD_ID) || id.getPath().equals(capstone)) continue;
			if (!tracker.getOrStartProgress(holder).isDone()) return false;
		}
		return true;
	}

	public static void setOverride(MinecraftServer server, int day) {
		if (day < AUTO || day > LAST_DAY) throw new IllegalArgumentException("Invalid Advent day " + day);
		var schedule = state(server);
		schedule.override = day;
		schedule.setDirty();
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, ChristmasMod.id("advent_day"), DAY_TRIGGER);
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			configure(AdventSettings.load(FabricLoader.getInstance().getConfigDir().resolve(AdventSettings.FILE)));
			ChristmasMod.LOGGER.info("Advent schedule: {}", settings.describe());
		});
		Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, ChristmasMod.id("advent_day"), AdventLootCondition.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DayPayload.TYPE, DayPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			int day = day(server);
			sync(handler.player, day);
			DAY_TRIGGER.fire(handler.player, day);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			var schedule = state(server);
			int day = day(server);
			if (day != schedule.lastDay) {
				int previous = schedule.lastDay;
				schedule.lastDay = day;
				for (var player : server.getPlayerList().getPlayers()) {
					sync(player, day);
					if (player.containerMenu instanceof net.minecraft.world.inventory.AbstractCraftingMenu crafting)
						crafting.slotsChanged(crafting.getInputGridSlots().getFirst().container);
					if (player.containerMenu != player.inventoryMenu && day < previous) player.closeContainer();
					if (previous >= 0 && day > previous) {
						player.sendSystemMessage(Component.literal(settings.dateLabel(day) + " • " + TITLES[day]), true);
						player.playSound(ModSounds.JINGLE, 1, 1);
					}
				}
			}
			if (server.getTickCount() % 20 == 0) {
				for (var player : server.getPlayerList().getPlayers()) DAY_TRIGGER.fire(player, day);
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
			var command = Commands.literal("day").executes(context -> report(context.getSource()));
			var operator = Commands.<net.minecraft.commands.CommandSourceStack>hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS);
			command.then(Commands.literal("auto").requires(operator)
					.executes(context -> { setOverride(context.getSource().getServer(), AUTO); return report(context.getSource()); }));
			for (int day = 0; day <= LAST_DAY; day++) {
				int override = day;
				command.then(Commands.literal(Integer.toString(day)).requires(operator).executes(context -> {
					setOverride(context.getSource().getServer(), override);
					return report(context.getSource());
				}));
			}
			dispatcher.register(Commands.literal("christmas").then(command));
		});
	}

	private static int report(net.minecraft.commands.CommandSourceStack source) {
		int day = day(source.getServer());
		var current = settings;
		source.sendSuccess(() -> Component.literal(day == 0
				? "Advent opens " + current.dateLabel(1) + " at " + current.start().toLocalTime() + " (" + current.zone().getId() + ")."
				: "Advent day " + day + " • " + TITLES[day]), false);
		return day;
	}

	private static void sync(ServerPlayer player, int day) {
		var recipes = player.level().getServer().getRecipeManager().getLearnableRecipes();
		List<RecipeHolder<?>> locked = recipes.stream().filter(recipe -> itemDay(recipe.id().identifier()) > day).toList();
		List<RecipeHolder<?>> open = recipes.stream().filter(recipe -> {
			int required = itemDay(recipe.id().identifier());
			return required > 0 && required <= day;
		}).toList();
		player.resetRecipes(locked);
		player.awardRecipes(open);
		if (ServerPlayNetworking.canSend(player, DayPayload.TYPE))
			ServerPlayNetworking.send(player, new DayPayload(day, day > 0 ? settings.dateLabel(day) : ""));
	}

	/** The active day and the date it stands for under the server's schedule, for the client's toast. */
	public record DayPayload(int day, String date) implements CustomPacketPayload {
		public static final Type<DayPayload> TYPE = new Type<>(ChristmasMod.id("advent_day"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DayPayload> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, DayPayload::day, ByteBufCodecs.STRING_UTF8, DayPayload::date, DayPayload::new);
		@Override public Type<DayPayload> type() { return TYPE; }
	}
}
