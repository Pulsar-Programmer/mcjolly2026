package net.christmasmc.christmas.advent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import it.unimi.dsi.fastutil.ints.IntList;
import net.christmasmc.christmas.ChristmasMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Bees;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.OminousBottleAmplifier;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity.Occupant;

/** Built from the world's enabled items and synchronized registries, after components are bound. */
public final class WishCatalog {
	public static final int BUDGET = 500;
	public static final int MAX_LINES = 8;
	// Button ranges are fixed so an out-of-range catalog index can never select a different action.
	static final int INDEX_RANGE = 32768;
	private static final TagKey<Item> EXTRA_GIFTS = TagKey.create(Registries.ITEM, ChristmasMod.id("extra_wish_items"));
	private static final Set<String> UNOBTAINABLE = Set.of(
			"air", "barrier", "bedrock", "budding_amethyst", "chain_command_block", "chorus_plant",
			"command_block", "command_block_minecart", "debug_stick", "dirt_path", "end_portal_frame",
			"farmland", "frogspawn", "jigsaw", "knowledge_book", "light", "player_head", "reinforced_deepslate",
			"repeating_command_block", "spawner", "structure_block", "structure_void", "suspicious_gravel",
			"suspicious_sand", "test_block", "test_instance_block", "trial_spawner", "vault");

	/** Quest rewards and Santa's own Golden Present stay earned, never wished for. */
	private static final Set<String> NOT_WISHABLE = Set.of(
			"golden_present", "lost_sack", "christmas_parcel", "festive_harness", "sleigh_bell");

	public record Gift(ItemStack sample, String key, int price, int limit) {
		public Item item() { return sample.getItem(); }
		public String name() { return key.substring(key.indexOf(':') + 1).replace('_', ' '); }
		public Component label() {
			if (key.equals("minecraft:bee_nest_with_bees")) return Component.literal("Bee Nest (3 Bees)");
			if (item() != Items.ENCHANTED_BOOK && item() != Items.GOAT_HORN && item() != Items.OMINOUS_BOTTLE
					&& item() != Items.FIREWORK_ROCKET && !sample.has(DataComponents.POTION_CONTENTS)) return sample.getHoverName();
			// Put the distinguishing part first so even a narrow list shows which book was selected.
			String text = name().replace("enchanted book ", "");
			StringBuilder label = new StringBuilder();
			for (String word : text.split(" ")) {
				if (!label.isEmpty()) label.append(' ');
				label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
			}
			return Component.literal(label.toString());
		}
	}

	private static Gift gift(ItemStack stack, String key, int price) {
		int limit = Math.min(stack.getMaxStackSize(), BUDGET / price);
		if (stack.is(Items.DIAMOND)) limit = 32;
		if (stack.is(Items.DIAMOND_BLOCK)) limit = 3;
		if (stack.is(Items.DRAGON_EGG) || stack.getItem() instanceof MapItem) limit = 1;
		return new Gift(stack, key, price, limit);
	}

	private static int price(ItemStack stack, String path) {
		if (path.startsWith("netherite_") && !path.equals("netherite_upgrade_smithing_template")) {
			return switch (path) {
				case "netherite_block" -> 500;
				case "netherite_ingot" -> 60;
				case "netherite_scrap" -> 15;
				default -> 140;
			};
		}
		if (path.endsWith("_smithing_template")) return 45;
		if (path.startsWith("music_disc_") || path.endsWith("_pottery_sherd")) return 20;
		if (path.endsWith("_shulker_box") || path.equals("shulker_box")) return 30;
		if (path.endsWith("_map")) return 30;
		if (path.endsWith("_bucket")) return 12;
		if (path.endsWith("_sapling") || path.endsWith("_seeds") || path.endsWith("_propagule")) return 2;
		return switch (path) {
			case "dragon_egg" -> 500;
			case "elytra" -> 200;
			case "beacon", "nether_star", "mace", "heavy_core", "miracle_bell", "north_star_staff", "starlight_blade" -> 150;
			case "trident", "totem_of_undying", "enchanted_golden_apple", "dragon_head", "end_crystal" -> 80;
			case "diamond_block" -> 140;
			case "diamond_chestplate", "cryo_chestplate" -> 120;
			case "diamond_leggings", "cryo_leggings" -> 105;
			case "cryo_helmet" -> 75;
			case "cryo_boots" -> 60;
			case "cryo_ingot" -> 30;
			case "gingerbread_golem_kit", "nutcracker_kit" -> 20;
			case "holiday_stocking" -> 4;
			case "starlight_carrot" -> 12;
			case "diamond_helmet", "diamond_horse_armor", "diamond_nautilus_armor" -> 75;
			case "diamond_boots", "heart_of_the_sea", "conduit", "wither_skeleton_skull", "santa_hat",
					"santa_coat", "santa_pants", "santa_boots", "golden_bell", "enchanted_book" -> 60;
			case "diamond_axe", "diamond_pickaxe", "diamond_ore", "deepslate_diamond_ore", "ancient_debris" -> 45;
			case "diamond_sword", "diamond_hoe", "diamond_spear", "ominous_trial_key", "recovery_compass" -> 30;
			case "diamond", "diamond_shovel", "shulker_shell", "echo_shard", "trial_key", "sponge", "wet_sponge" -> 15;
			case "gold_block", "raw_gold_block", "golden_apple", "emerald_block" -> 36;
			case "iron_block", "raw_iron_block" -> 18;
			case "copper_block", "raw_copper_block", "coal_block", "redstone_block" -> 9;
			case "lapis_block" -> 18;
			case "iron_ingot", "raw_iron", "lapis_lazuli", "quartz", "amethyst_shard", "glowstone_dust", "leather",
					"packed_ice", "cooked_beef", "cooked_porkchop", "firework_rocket", "honeycomb", "experience_bottle" -> 2;
			case "gold_ingot", "raw_gold", "emerald", "golden_carrot", "obsidian", "slime_ball", "gunpowder",
					"prismarine_crystals", "prismarine_shard", "nether_wart", "honey_bottle", "book", "ender_pearl" -> 4;
			case "blaze_rod", "breeze_rod", "ender_eye", "phantom_membrane", "ghast_tear", "crying_obsidian",
					"sea_lantern", "bookshelf", "blue_ice", "iron_ore", "deepslate_iron_ore", "nautilus_shell" -> 8;
			case "workshop_coin", "gold_ore", "deepslate_gold_ore", "emerald_ore", "deepslate_emerald_ore",
					"sniffer_egg", "turtle_egg", "stardust", "hopper" -> 12;
			default -> switch (stack.getRarity()) {
				case EPIC -> 80;
				case RARE -> 30;
				case UNCOMMON -> 8;
				default -> stack.getMaxStackSize() == 1 ? 10 : 1;
			};
		};
	}

	private static List<Gift> build(Level level) {
		List<Gift> gifts = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			var id = BuiltInRegistries.ITEM.getKey(item);
			String path = id.getPath();
			if (!id.getNamespace().equals("minecraft") && !id.getNamespace().equals(ChristmasMod.MOD_ID)
					&& !item.getDefaultInstance().is(EXTRA_GIFTS)) continue;
			if (!item.isEnabled(level.enabledFeatures()) || item instanceof SpawnEggItem || path.endsWith("_spawn_egg")
					|| path.startsWith("infested_") || UNOBTAINABLE.contains(path)
					|| (id.getNamespace().equals(ChristmasMod.MOD_ID) && NOT_WISHABLE.contains(path))) continue;
			// Component-bearing items get real survival variants below, never an empty potion or book.
			if (item == Items.POTION || item == Items.LINGERING_POTION || item == Items.SPLASH_POTION
					|| item == Items.TIPPED_ARROW || item == Items.ENCHANTED_BOOK || item == Items.GOAT_HORN
					|| item == Items.OMINOUS_BOTTLE || item == Items.FIREWORK_ROCKET) continue;
			var sample = item.getDefaultInstance();
			if (item == Items.WRITTEN_BOOK) sample.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
					Filterable.passThrough("Merry Christmas"), "Santa Claus", 0,
					List.of(Filterable.passThrough(Component.literal("Ho ho ho! May your winter be full of adventure."))), true));
			if (item == Items.SUSPICIOUS_STEW) sample.set(DataComponents.SUSPICIOUS_STEW_EFFECTS,
					new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(MobEffects.NIGHT_VISION, 100))));
			if (item == Items.FIREWORK_STAR) sample.set(DataComponents.FIREWORK_EXPLOSION,
					new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL, IntList.of(0xb02e26), IntList.of(), false, false));
			gifts.add(gift(sample, id.toString(), price(sample, path)));
		}
		var nest = new ItemStack(Items.BEE_NEST);
		nest.set(DataComponents.BEES, new Bees(List.of(Occupant.create(0), Occupant.create(100), Occupant.create(200))));
		gifts.add(new Gift(nest, "minecraft:bee_nest_with_bees", 20, 1));
		level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(holder -> {
			var id = holder.key().identifier();
			if (!id.getNamespace().equals("minecraft")) return;
			for (int rank = holder.value().getMinLevel(); rank <= holder.value().getMaxLevel(); rank++) {
				var book = EnchantmentHelper.createBook(new EnchantmentInstance(holder, rank));
				String suffix = holder.value().getMaxLevel() == 1 ? "" : "_" + rank;
				gifts.add(gift(book, "minecraft:enchanted_book_" + id.getPath() + suffix, 60));
			}
		});
		level.registryAccess().lookupOrThrow(Registries.INSTRUMENT).listElements().forEach(holder -> {
			var id = holder.key().identifier();
			if (id.getNamespace().equals("minecraft") && id.getPath().endsWith("_goat_horn"))
				gifts.add(gift(InstrumentItem.create(Items.GOAT_HORN, holder), id.toString(), 20));
		});
		BuiltInRegistries.POTION.listElements().forEach(holder -> {
			var id = holder.key().identifier();
			if (!id.getNamespace().equals("minecraft") || holder.is(Potions.LUCK) || !holder.value().isEnabled(level.enabledFeatures())) return;
			for (var item : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW)) {
				String type = BuiltInRegistries.ITEM.getKey(item).getPath();
				gifts.add(gift(PotionContents.createItemStack(item, holder), "minecraft:" + type + "_of_" + id.getPath(),
						item == Items.TIPPED_ARROW ? 3 : 15));
			}
		});
		for (int i = 1; i <= 5; i++) {
			var bottle = new ItemStack(Items.OMINOUS_BOTTLE);
			bottle.set(DataComponents.OMINOUS_BOTTLE_AMPLIFIER, new OminousBottleAmplifier(i - 1));
			gifts.add(gift(bottle, "minecraft:ominous_bottle_" + i, 15));
		}
		for (int i = 1; i <= 3; i++) {
			var rocket = new ItemStack(Items.FIREWORK_ROCKET);
			rocket.set(DataComponents.FIREWORKS, new Fireworks(i, List.of()));
			gifts.add(gift(rocket, "minecraft:firework_rocket_" + i, i + 1));
		}
		gifts.sort(Comparator.comparing(Gift::key));
		if (gifts.size() >= INDEX_RANGE) throw new IllegalStateException("Too many wish items");
		return List.copyOf(gifts);
	}

	private static final Pattern LINE = Pattern.compile("(?:(\\d{1,3})\\s*x?\\s+)?((?:[a-z0-9_]+:)?[a-z0-9_ ]+)");

	/** Only the eight chosen indices and quantities are synchronized, regardless of catalog size. */
	public static final class Draft extends SimpleContainerData {
		private static final int REVIEW = MAX_LINES * 2;
		private static final int ERROR = REVIEW + 1;
		public final List<Gift> gifts;
		private final Map<String, Integer> byName = new HashMap<>();
		private int revision;

		public Draft(Level level) {
			super(ERROR + 1);
			gifts = build(level);
			for (int i = 0; i < gifts.size(); i++) {
				var key = gifts.get(i).key();
				byName.put(key, i);
				String path = key.substring(key.indexOf(':') + 1);
				if (key.startsWith("minecraft:")) byName.put(path, i);
				else byName.putIfAbsent(path, i);
			}
		}

		@Override public void set(int index, int value) {
			super.set(index, value);
			revision++;
		}

		public int revision() { return revision; }

		public List<Integer> selected() {
			List<Integer> result = new ArrayList<>();
			for (int i = 0; i < MAX_LINES; i++) if (get(i) != 0) result.add(get(i) - 1);
			return result;
		}

		private int slot(int index) {
			for (int i = 0; i < MAX_LINES; i++) if (get(i) == index + 1) return i;
			return -1;
		}

		public int count(int index) {
			int slot = slot(index);
			return slot < 0 ? 0 : get(MAX_LINES + slot);
		}

		void quantity(int index, int amount) {
			int slot = slot(index);
			if (slot < 0 && amount == 0) return;
			if (slot < 0) slot = slot(-1);
			if (slot < 0) return;
			set(slot, amount == 0 ? 0 : index + 1);
			set(MAX_LINES + slot, amount);
		}

		public int remaining() {
			int stars = BUDGET;
			for (int i = 0; i < MAX_LINES; i++)
				if (get(i) != 0) stars -= get(MAX_LINES + i) * gifts.get(get(i) - 1).price();
			return stars;
		}

		public int room(int index) {
			if (count(index) == 0 && slot(-1) < 0) return 0;
			var gift = gifts.get(index);
			return Math.min(gift.limit() - count(index), remaining() / gift.price());
		}

		public boolean reviewing() { return get(REVIEW) != 0; }
		public boolean full() { return get(ERROR) == 1; }
		public boolean noDestination() { return get(ERROR) >= 2; }
		public int missingIndex() { return get(ERROR) - 2; }
		void review(boolean review) {
			set(REVIEW, review ? 1 : 0);
			set(ERROR, 0);
		}
		void inventoryFull() { set(ERROR, 1); }
		void missingMap(int index) { set(ERROR, 2 + index); }

		public int find(String name) {
			String input = name.strip().toLowerCase(Locale.ROOT).replace(' ', '_');
			if (byName.containsKey(input)) return byName.get(input);
			if (input.startsWith("minecraft:")) input = input.substring(10);
			String key = switch (input) {
				case "steak", "steaks" -> "cooked_beef";
				case "torches" -> "torch";
				case "redstone_dust" -> "redstone";
				case "slimeball", "slimeballs" -> "slime_ball";
				case "iron", "gold", "copper" -> input + "_ingot";
				case "firework_rocket", "firework_rockets", "rockets" -> "firework_rocket_1";
				case "ominous_bottle" -> "ominous_bottle_1";
				case "goat_horn" -> "ponder_goat_horn";
				case "enchanted_book", "mending" -> "enchanted_book_mending";
				case "potion", "splash_potion", "lingering_potion", "tipped_arrow" -> input + "_of_water";
				case "bee_nest_with_3_bees", "bees" -> "bee_nest_with_bees";
				default -> input.endsWith("s") ? input.substring(0, input.length() - 1) : input;
			};
			return byName.getOrDefault(key, -1);
		}

		String readLine(String text) {
			var match = LINE.matcher(text.strip().toLowerCase(Locale.ROOT));
			if (!match.matches()) return "Write one gift per line, like “3 diamonds”.";
			int amount = match.group(1) == null ? 1 : Integer.parseInt(match.group(1));
			int index = find(match.group(2));
			if (index < 0) return "That gift isn't in Santa’s catalog. Visit empty-handed to search.";
			var gift = gifts.get(index);
			if (amount < 1 || count(index) + amount > gift.limit())
				return "Choose 1 to " + gift.limit() + " of " + gift.name() + ".";
			if (count(index) == 0 && selected().size() == MAX_LINES) return "Choose up to " + MAX_LINES + " different gifts.";
			if (amount > room(index)) return "Keep the whole list within " + BUDGET + " stars.";
			quantity(index, count(index) + amount);
			return null;
		}
	}

	private WishCatalog() {}
}
