package net.christmasmc.christmas.test;

import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

enum ManualQaScene {
	SLEIGH(
			"Sleigh driving, hitching and flight",
			"""
					fill ~-8 ~-1 ~4 ~8 ~-1 ~12 minecraft:snow_block
					fill ~-8 ~-1 ~13 ~8 ~-1 ~24 minecraft:packed_ice
					fill ~-8 ~-1 ~25 ~8 ~-1 ~32 minecraft:blue_ice
					setblock ~-2 ~ ~9 minecraft:snow_block
					summon christmas:sleigh ~0.5 ~ ~2.5
					summon christmas:reindeer ~-2.5 ~ ~2.5 {NoAI:1b,advent_red_nose:0b}
					summon christmas:reindeer ~2.5 ~ ~2.5 {NoAI:1b,advent_red_nose:1b}
					summon christmas:reindeer ~4.5 ~ ~3.5 {NoAI:1b,advent_red_nose:0b}
					summon minecraft:husk ~0.5 ~ ~19.5 {NoAI:1b,PersistenceRequired:1b}
					give @s minecraft:golden_carrot 8
					give @s christmas:reindeer_harness 4
					give @s christmas:gift_sack
					give @s minecraft:cookie 8
					give @s christmas:jingle_bell_bumper
					give @s minecraft:shears
					give @s christmas:stardust
					give @s christmas:santa_hat
					give @s christmas:santa_coat
					""",
			"Drive from stone onto snow, packed ice and blue ice. Press Space to hop over the snow block and watch for snow spray.",
			"Install the Gift Sack, then sneak-use the sleigh with an empty hand and store the cookies.",
			"Install the bumper and drive into the husk at speed to check knockback. Try Stardust before hitching to check the rejection.",
			"Tame the adults with golden carrots. Use a harness on each deer, then on the sleigh. Try a third hitch, then sneak-use shears to unhitch and reattach.",
			"With the red-nosed deer hitched, apply Stardust. Use Space to climb and S to descend. Compare flight speed with and without both Santa pieces."
	),
	REINDEER(
			"Reindeer taming, riding and red noses",
			"""
					fill ~-8 ~-1 ~2 ~8 ~-1 ~28 minecraft:snow_block
					fill ~-8 ~ ~2 ~8 ~ ~2 minecraft:spruce_fence
					fill ~-8 ~ ~28 ~8 ~ ~28 minecraft:spruce_fence
					fill ~-8 ~ ~3 ~-8 ~ ~27 minecraft:spruce_fence
					fill ~8 ~ ~3 ~8 ~ ~27 minecraft:spruce_fence
					setblock ~ ~ ~2 minecraft:spruce_fence_gate
					fill ~-3 ~ ~15 ~3 ~ ~15 minecraft:snow_block
					summon christmas:reindeer ~-4.5 ~ ~6.5 {advent_red_nose:0b,Tags:["qa_plain"]}
					summon christmas:reindeer ~0.5 ~ ~8.5 {advent_red_nose:0b,Tags:["qa_golden"]}
					summon christmas:reindeer ~4.5 ~ ~6.5 {advent_red_nose:1b,Tags:["qa_red"]}
					give @s minecraft:carrot 32
					give @s minecraft:golden_carrot 4
					give @s christmas:starlight_carrot 4
					give @s minecraft:saddle 3
					""",
			"Use the three adults to try carrots, golden carrots and Starlight Carrots. The red-nosed deer is the one farthest right at spawn.",
			"Use a saddle on a tamed deer and mount with an empty hand. Ride and jump using Space.",
			"After taming, feed the first post-tame Starlight Carrot. Compare speed and jump strength before and after, then repeat the feeding and check that the stats stay put.",
			"At night, give yourself Darkness and mount the red-nosed deer. Check that Darkness disappears and Night Vision appears."
	),
	WORKSHOP(
			"Elf trading and the Toymaker's Workbench",
			"""
					setblock ~ ~ ~4 christmas:toymakers_workbench
					summon christmas:elf ~-3.5 ~ ~4.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b}
					summon christmas:elf ~3.5 ~ ~4.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b}
					summon christmas:elf ~-5.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b,advent_trade_xp:5}
					summon christmas:elf ~-5.5 ~ ~12.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b,advent_trade_xp:12}
					summon christmas:elf ~5.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b,advent_trade_xp:5}
					summon christmas:elf ~5.5 ~ ~12.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b,advent_trade_xp:12}
					give @s minecraft:emerald 16
					give @s christmas:gingerbread_cookie 16
					give @s christmas:workshop_coin 32
					give @s christmas:permafrost_ore 8
					give @s christmas:peppermint_shard 24
					give @s christmas:cryo_ingot 32
					give @s minecraft:bow
					give @s minecraft:packed_ice 8
					give @s minecraft:dispenser
					give @s minecraft:iron_ingot 8
					give @s minecraft:iron_chain 8
					give @s christmas:krampus_chain 8
					give @s minecraft:tripwire_hook 8
					""",
			"Bakers are left of the workbench, Tinkers are right. The nearest elves are Level 1, then Level 2 and Level 3 farther back.",
			"Use an emerald on each kind of elf. Hand over four cookies for four coins. Try again the same day and after /time add 24000.",
			"Use one coin to preview each offer. Use a full stack to pay 2, 3 or 4 coins for the three tiers.",
			"In the workbench, place Permafrost Ore in the grid. Insert a Peppermint Shard in the catalyst slot and check that taking the Cryo Ingot uses one shard.",
			"Use the remaining ingredients to craft Cryo armor, an Icicle Bow, a Snowball Cannon and a Chain Grapple."
	),
	PRESENTS(
			"Presents, recipient locks and stockings",
			"""
					setblock ~-3 ~ ~3 christmas:red_present
					setblock ~-1 ~ ~3 christmas:green_present
					setblock ~1 ~ ~3 christmas:blue_present
					setblock ~3 ~ ~3 christmas:golden_present
					item replace block ~-3 ~ ~3 container.0 with minecraft:cookie 4
					item replace block ~-1 ~ ~3 container.0 with minecraft:emerald 2
					item replace block ~1 ~ ~3 container.0 with minecraft:diamond
					setblock ~-4 ~ ~6 christmas:red_present{recipient:"QA_Other_Player"}
					setblock ~4 ~ ~6 minecraft:anvil
					fill ~-2 ~ ~9 ~2 ~2 ~9 minecraft:spruce_planks
					setblock ~-1 ~1 ~8 christmas:holiday_stocking[facing=north]
					setblock ~1 ~ ~8 christmas:gift_wrapper
					setblock ~2 ~ ~8 minecraft:redstone_block
					give @s christmas:green_present 2
					give @s minecraft:diamond 5
					give @s christmas:wrapping_paper 8
					experience add @s 20 levels
					""",
			"Open the four gifts in the front row with an empty hand. Listen for a jingle, watch for confetti and check the storage UI.",
			"Try the red gift behind the row on the left. Look for Slowness, smoke and the Naughtiness message.",
			"Rename a green present to your exact player name at the anvil, place it and open it. Make a second one for another name and try it yourself.",
			"Open the stocking on the back wall. Shift-click diamonds into the Gift Wrapper, choose a color and click Wrap gift. Check that one paper was used from inventory. Place and open the gift."
	),
	COMBAT(
			"Combat tools, bosses and Naughtiness",
			"""
					fill ~-2 ~ ~12 ~2 ~4 ~12 minecraft:stone_bricks
					fill ~-2 ~-2 ~10 ~2 ~-2 ~11 minecraft:stone
					fill ~-2 ~-1 ~10 ~2 ~-1 ~11 minecraft:water
					summon minecraft:husk ~-5.5 ~ ~7.5 {NoAI:1b,PersistenceRequired:1b}
					summon minecraft:husk ~5.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b}
					summon minecraft:husk ~-5.5 ~ ~13.5 {NoAI:1b,PersistenceRequired:1b}
					summon minecraft:husk ~5.5 ~ ~14.5 {NoAI:1b,PersistenceRequired:1b}
					summon christmas:reindeer ~-5.5 ~ ~2.5 {NoAI:1b,Tags:["qa_bell_ally"]}
					setblock ~-4 ~ ~3 christmas:red_present{recipient:"QA_Other_Player"}
					setblock ~4 ~ ~3 minecraft:chest
					item replace block ~4 ~ ~3 container.0 with minecraft:packed_ice 16
					item replace block ~4 ~ ~3 container.1 with minecraft:blue_ice 16
					fillbiome ~-7 ~-1 ~-4 ~7 ~6 ~7 minecraft:ice_spikes
					give @s christmas:chain_grapple
					give @s christmas:snowball_cannon
					give @s christmas:icicle_bow
					give @s minecraft:arrow 32
					give @s christmas:frostbite_potion 6
					give @s christmas:frost_sword
					give @s christmas:north_star_staff
					give @s christmas:starlight_blade
					give @s christmas:miracle_bell
					give @s minecraft:golden_carrot 4
					give @s minecraft:shield
					give @s minecraft:golden_apple 8
					give @s minecraft:iron_helmet
					give @s minecraft:iron_chestplate
					give @s minecraft:iron_leggings
					give @s minecraft:iron_boots
					""",
			"Grapple the wall to pull yourself, then grapple a husk to yank and chill it.",
			"Try the cannon empty, then take one type of ice ammo at a time from the chest. Shoot the Icicle Bow at a mob and at the wall just above the water.",
			"Try the Frostbite Potion and Frost Sword on husks. Use the staff and blade near surviving husks to see the homing shots.",
			"Use /time set 1000 near spawn to start a blizzard. Sneak-use the staff or blade to calm it.",
			"Raise Naughtiness by opening the locked gift repeatedly. Tame the nearby reindeer and use the chat shortcut to hurt it. Use the Miracle Bell to check healing and a reset to zero.",
			"The boss summon shortcuts are in chat. Summon one about 10 blocks ahead in open space to see its boss bar and chain pull in Survival."
	),
	HELPERS(
			"Nutcracker and Gingerbread Golem summons",
			"""
					fill ~-11 ~ ~3 ~-2 ~ ~3 minecraft:spruce_fence
					fill ~-11 ~ ~10 ~-2 ~ ~10 minecraft:spruce_fence
					fill ~-11 ~ ~4 ~-11 ~ ~9 minecraft:spruce_fence
					fill ~-2 ~ ~4 ~-2 ~ ~9 minecraft:spruce_fence
					setblock ~-6 ~ ~3 minecraft:spruce_fence_gate
					summon minecraft:husk ~-6.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b}
					summon minecraft:husk ~-8.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b}
					setblock ~5 ~ ~4 minecraft:chest
					setblock ~4 ~-1 ~5 minecraft:farmland[moisture=7]
					setblock ~4 ~ ~5 minecraft:wheat[age=7]
					setblock ~5 ~-1 ~6 minecraft:farmland[moisture=7]
					setblock ~5 ~ ~6 minecraft:carrots[age=7]
					setblock ~6 ~ ~5 minecraft:snow[layers=2]
					give @s christmas:nutcracker_kit 3
					give @s christmas:gingerbread_golem_kit 3
					""",
			"Use a Nutcracker Kit on the floor inside the left pen, then watch it shoot walnuts at the husks.",
			"Use a Golem Kit on the square at the center of the crops and snow, just behind the chest. Watch for replanted crops, cleared snow and deposited items."
	),
	SANTA(
			"Santa and the Wish List exchange",
			"""
					summon christmas:santa ~0.5 ~ ~3.5 {NoAI:1b,PersistenceRequired:1b}
					setblock ~5 ~ ~11 christmas:chimney
					setblock ~9 ~ ~11 christmas:fireplace_brick
					setblock ~7 ~ ~13 minecraft:spruce_leaves[persistent=true]
					setblock ~7 ~1 ~13 christmas:star_tree_topper
					setblock ~6 ~ ~13 christmas:red_ornament
					setblock ~8 ~ ~13 minecraft:spruce_planks
					setblock ~8 ~ ~12 christmas:fairy_lights[facing=north]
					give @s minecraft:writable_book 2
					give @s christmas:workshop_coin 32
					give @s christmas:milk_and_cookies 2
					""",
			"Visit empty-handed and listen for Ho ho ho! Search for elytra, then clear search and Shift-click diamonds for 32. Review and close without sending.",
			"Sign a Wish List with elytra, mending and 4 jungle saplings on separate lines. Review and send. Check the gifts and try a second wish.",
			"Trade 16 Workshop Coins for a relic and Golden Present even after using your wish.",
			"Optional arrival test. At the hearth on the right, set day 12 and midnight. Place Milk and Cookies on the floor between the Chimney and Fireplace Brick. Set day 13 and watch for another Santa."
	),
	DECOR(
			"Decor, icing and consumables",
			"""
					setblock ~-4 ~ ~4 christmas:gingerbread_block
					setblock ~-2 ~ ~4 christmas:gingerbread_door[half=lower]
					setblock ~-2 ~1 ~4 christmas:gingerbread_door[half=upper]
					setblock ~ ~ ~4 christmas:gingerbread_fence
					setblock ~2 ~ ~4 christmas:gingerbread_stairs
					setblock ~4 ~ ~4 christmas:gingerbread_slab
					setblock ~6 ~ ~4 christmas:gingerbread_trapdoor
					fill ~-5 ~ ~9 ~5 ~3 ~9 minecraft:spruce_planks
					fill ~-5 ~3 ~7 ~5 ~3 ~8 minecraft:spruce_planks
					setblock ~-4 ~1 ~8 christmas:fairy_lights[facing=north]
					setblock ~-2 ~ ~8 christmas:red_ornament
					setblock ~ ~2 ~8 christmas:gold_ornament[hanging=true]
					setblock ~2 ~ ~8 christmas:snowglobe
					fill ~4 ~ ~7 ~6 ~ ~8 christmas:gumdrop_block
					fill ~4 ~0 ~11 ~6 ~4 ~11 minecraft:spruce_planks
					setblock ~5 ~ ~12 minecraft:powder_snow
					give @s christmas:piping_bag
					give @s christmas:fairy_lights 8
					give @s christmas:red_ornament 4
					give @s christmas:green_ornament 4
					give @s christmas:blue_ornament 4
					give @s christmas:gold_ornament 4
					give @s christmas:snowglobe
					give @s christmas:gumdrop_block 8
					give @s christmas:candy_cane 8
					give @s christmas:hot_cocoa 3
					give @s christmas:spiced_cocoa 3
					""",
			"Use the Piping Bag repeatedly on each gingerbread shape. Check all icing states and both halves of the door.",
			"Try lights on the wall, standing and hanging ornaments under the eaves, the Snowglobe, and jumping onto Gumdrop Blocks.",
			"Eat Candy Cane for Speed. Get chilled in the powder snow behind the right-hand column, then compare Hot Cocoa and Spiced Cocoa."
	),
	ADVENT(
			"Advent gating, North Pole Compass and Solstice Blizzards",
			"""
					fill ~-8 ~-1 ~5 ~7 ~-1 ~20 minecraft:snow_block
					fillbiome ~-8 ~-2 ~-4 ~7 ~8 ~20 minecraft:ice_spikes
					setblock ~-3 ~ ~2 christmas:toymakers_workbench
					setblock ~1 ~-2 ~2 minecraft:stone
					setblock ~1 ~-1 ~2 minecraft:water
					give @s christmas:north_pole_compass
					give @s christmas:permafrost_ore
					give @s christmas:peppermint_shard
					give @s christmas:north_star_staff
					""",
			"Try /christmas day 0, 3, 4, 8, 13 and auto. Check item tooltips and compare workbench access on days 3 and 4.",
			"Set day 9 and /time set 1000. Stand by the water beside spawn to see snow particles and freezing. Sneak-use the staff on day 13 to calm the storm.",
			"On day 11 or later, use the compass and follow its reported direction. The actual outpost generates on the snow pad ahead.",
			"Optionally save and reopen this world from Singleplayer to verify that the day override persists."
	);

	static final String WORLD_SETTINGS = """
			gamerule minecraft:spawn_mobs false
			gamerule minecraft:keep_inventory true
			gamerule minecraft:advance_time false
			gamerule minecraft:advance_weather false
			gamerule minecraft:random_tick_speed 0
			time set noon
			christmas day 13
			""";
	static final String PLATFORM = "fill ~-12 ~-1 ~-12 ~12 ~-1 ~35 minecraft:stone\n";
	static final String POSITION_PLAYER = "spawnpoint @s ~ ~ ~\ntp @s ~0.5 ~ ~0.5 0 0\n";

	final String title;
	final String commands;
	final String[] steps;

	ManualQaScene(String title, String commands, String... steps) {
		this.title = title;
		this.commands = commands;
		this.steps = steps;
	}

	static ManualQaScene fromNumber(String number) {
		for (ManualQaScene scene : values()) {
			if (Integer.toString(scene.ordinal() + 1).equals(number)) return scene;
		}
		throw new IllegalArgumentException("Choose a Minecraft QA scene from 1 to " + values().length + ".");
	}

	BlockPos origin(long seed) {
		if (this != ADVENT) return new BlockPos(0, 100, 0);
		RandomSource random = RandomSource.create(seed);
		return new BlockPos(random.nextInt(8) * 16 + 8, 100, random.nextInt(8) * 16 + 8 - 12);
	}

	void install(ServerLevel level, ServerPlayer player, BlockPos origin, boolean configureWorld) {
		for (int x = (origin.getX() - 12) >> 4; x <= (origin.getX() + 12) >> 4; x++) {
			for (int z = (origin.getZ() - 12) >> 4; z <= (origin.getZ() + 35) >> 4; z++) {
				level.getChunk(x, z);
			}
		}
		MinecraftServer server = level.getServer();
		CommandSourceStack source = server.createCommandSourceStack().withEntity(player).withLevel(level)
				.withPosition(Vec3.atLowerCornerOf(origin)).withSuppressedOutput();
		Stream<String> arenaCommands = Stream.of(PLATFORM, POSITION_PLAYER, commands).flatMap(String::lines);
		Stream<String> setup = configureWorld ? Stream.concat(WORLD_SETTINGS.lines(), arenaCommands) : arenaCommands;
		for (String command : setup.toList()) {
			boolean[] success = new boolean[1];
			server.getCommands().performPrefixedCommand(source.withCallback((ok, result) -> success[0] = ok), command);
			if (!success[0]) throw new IllegalStateException(title + " setup failed at: " + command);
		}
	}
}
