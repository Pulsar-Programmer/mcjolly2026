package net.christmasmc.christmas.test;

import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

enum ManualQaScene {
	SLEIGH(
			"Sleigh driving, hitching and flight",
			"""
					fill ~-8 ~-1 ~4 ~8 ~-1 ~12 minecraft:snow_block
					fill ~-8 ~-1 ~13 ~8 ~-1 ~24 minecraft:packed_ice
					fill ~-8 ~-1 ~25 ~8 ~-1 ~32 minecraft:blue_ice
					setblock ~-2 ~ ~9 minecraft:snow_block
					summon xmasjolly26:sleigh ~0.5 ~ ~2.5
					summon xmasjolly26:reindeer ~-2.5 ~ ~2.5 {NoAI:1b,advent_red_nose:0b}
					summon xmasjolly26:reindeer ~2.5 ~ ~2.5 {NoAI:1b,advent_red_nose:1b}
					summon xmasjolly26:reindeer ~4.5 ~ ~3.5 {NoAI:1b,advent_red_nose:0b}
					summon minecraft:husk ~0.5 ~ ~19.5 {NoAI:1b,PersistenceRequired:1b}
					give @s minecraft:golden_carrot 8
					give @s xmasjolly26:reindeer_harness 4
					give @s xmasjolly26:gift_sack
					give @s minecraft:cookie 8
					give @s xmasjolly26:jingle_bell_bumper
					give @s minecraft:shears
					give @s xmasjolly26:stardust
					give @s xmasjolly26:starlight_carrot 4
					give @s xmasjolly26:santa_hat
					give @s xmasjolly26:santa_coat
					""",
			"Drive from stone onto snow, packed ice and blue ice. Press Space to hop over the snow block and watch for snow spray.",
			"Install the Gift Sack, then sneak-use the sleigh with an empty hand and store the cookies.",
			"Install the bumper and drive into the husk at speed to check knockback. Try Stardust before hitching to check the rejection.",
			"Tame the adults with golden carrots. Use a harness on each deer, then on the sleigh. Try a third hitch, then sneak-use shears to unhitch and reattach.",
			"With the red-nosed deer hitched, apply Stardust. Use Space to climb and S to descend. Compare flight speed with and without both Santa pieces.",
			"Attach the plain deer first and red-nosed deer second. Check the red nose leads in flight. Compare the same straight run before feeding, after feeding each deer one Starlight Carrot, and after repeat feeding. Watch the team from a passenger or spectator view."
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
					summon xmasjolly26:reindeer ~-4.5 ~ ~6.5 {advent_red_nose:0b,Tags:["qa_plain"]}
					summon xmasjolly26:reindeer ~0.5 ~ ~8.5 {advent_red_nose:0b,Tags:["qa_golden"]}
					summon xmasjolly26:reindeer ~4.5 ~ ~6.5 {advent_red_nose:1b,Tags:["qa_red"]}
					give @s minecraft:carrot 32
					give @s minecraft:golden_carrot 4
					give @s xmasjolly26:starlight_carrot 4
					give @s minecraft:saddle 3
					""",
			"Use the three adults to try carrots, golden carrots and Starlight Carrots. The red-nosed deer is the one farthest right at spawn.",
			"Use a saddle on a tamed deer and mount with an empty hand. Ride and jump using Space. Compare the untamed and tamed models and listen for the collar bell while moving.",
			"After taming, feed the first post-tame Starlight Carrot. Compare speed and jump strength before and after, then repeat the feeding and check that the stats stay put.",
			"At night, give yourself Darkness and mount the red-nosed deer. Check that Darkness disappears and Night Vision appears."
	),
	WORKSHOP(
			"Elf trading and the Toymaker's Workbench",
			"""
					setblock ~ ~ ~4 xmasjolly26:toymakers_workbench
					summon xmasjolly26:elf ~-3.5 ~ ~4.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b}
					summon xmasjolly26:elf ~3.5 ~ ~4.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b}
					summon xmasjolly26:elf ~-5.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b,advent_trade_xp:5}
					summon xmasjolly26:elf ~-5.5 ~ ~12.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:0b,advent_trade_xp:12}
					summon xmasjolly26:elf ~5.5 ~ ~8.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b,advent_trade_xp:5}
					summon xmasjolly26:elf ~5.5 ~ ~12.5 {NoAI:1b,PersistenceRequired:1b,advent_tinker:1b,advent_trade_xp:12}
					give @s minecraft:emerald 16
					give @s xmasjolly26:gingerbread_cookie 16
					give @s xmasjolly26:workshop_coin 32
					give @s xmasjolly26:permafrost_ore 8
					give @s xmasjolly26:peppermint_shard 24
					give @s xmasjolly26:cryo_ingot 32
					give @s minecraft:bow
					give @s minecraft:packed_ice 8
					give @s minecraft:dispenser
					give @s minecraft:iron_ingot 8
					give @s minecraft:iron_chain 8
					give @s xmasjolly26:krampus_chain 8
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
					setblock ~-3 ~ ~3 xmasjolly26:red_present
					setblock ~-1 ~ ~3 xmasjolly26:green_present
					setblock ~1 ~ ~3 xmasjolly26:blue_present
					setblock ~3 ~ ~3 xmasjolly26:golden_present
					item replace block ~-3 ~ ~3 container.0 with minecraft:cookie 4
					item replace block ~-1 ~ ~3 container.0 with minecraft:emerald 2
					item replace block ~1 ~ ~3 container.0 with minecraft:diamond
					setblock ~-4 ~ ~6 xmasjolly26:red_present{recipient:"QA_Other_Player"}
					setblock ~4 ~ ~6 minecraft:anvil
					fill ~-2 ~ ~9 ~2 ~2 ~9 minecraft:spruce_planks
					setblock ~-1 ~1 ~8 xmasjolly26:holiday_stocking[facing=north]
					setblock ~1 ~ ~8 xmasjolly26:gift_wrapper
					give @s xmasjolly26:green_present 2
					give @s minecraft:diamond 5
					give @s xmasjolly26:green_wrapping_paper 8
					experience add @s 20 levels
					""",
			"Open the four gifts in the front row with an empty hand. Listen for a jingle, watch for confetti and check the storage UI.",
			"Try the red gift behind the row on the left. Look for Slowness, smoke and the Naughtiness message.",
			"Rename a green present to your exact player name at the anvil, place it and open it. Make a second one for another name and try it yourself.",
			"Open the stocking on the back wall. Shift-click diamonds into the Gift Wrapper, check the green preview, enter your username and click Wrap gift. Check that one paper was used from inventory. Place and open the gift."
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
					summon xmasjolly26:reindeer ~-5.5 ~ ~2.5 {NoAI:1b,Tags:["qa_bell_ally"]}
					setblock ~-4 ~ ~3 xmasjolly26:red_present{recipient:"QA_Other_Player"}
					setblock ~4 ~ ~3 minecraft:chest
					item replace block ~4 ~ ~3 container.0 with minecraft:packed_ice 16
					item replace block ~4 ~ ~3 container.1 with minecraft:blue_ice 16
					fillbiome ~-7 ~-1 ~-4 ~7 ~6 ~7 minecraft:ice_spikes
					give @s xmasjolly26:chain_grapple
					give @s xmasjolly26:snowball_cannon
					give @s xmasjolly26:icicle_bow
					give @s minecraft:arrow 32
					give @s xmasjolly26:frostbite_potion 6
					give @s xmasjolly26:frost_sword
					give @s xmasjolly26:north_star_staff
					give @s xmasjolly26:starlight_blade
					give @s xmasjolly26:miracle_bell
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
					give @s xmasjolly26:nutcracker_kit 3
					give @s xmasjolly26:gingerbread_golem_kit 3
					""",
			"Use a Nutcracker Kit on the floor inside the left pen, then watch it shoot walnuts at the husks.",
			"Use a Golem Kit on the square at the center of the crops and snow, just behind the chest. Watch for replanted crops, cleared snow and deposited items."
	),
	SANTA(
			"Santa and the Wish List exchange",
			"""
					summon xmasjolly26:santa ~0.5 ~ ~3.5 {NoAI:1b,PersistenceRequired:1b}
					give @s minecraft:writable_book 2
					give @s xmasjolly26:workshop_coin 32
					""",
			"Walk up and check Santa greets you by name with a candy cane or cookie. Visit empty-handed and listen for Ho ho ho! Try name and item-ID search, paging, Shift-click quantities and the 500-star limit. Review and close without sending, then reopen to check the draft was discarded.",
			"Sign a Wish List with elytra, mending and 4 jungle saplings on separate lines. Review and send. Check the gifts and try a second wish.",
			"Trade 16 Workshop Coins for a relic and Golden Present even after using your wish. Watch Santa’s eyes and smile during the laugh, then check that his face returns to idle."
	),
	DECOR(
			"Decor, icing and consumables",
			"""
					setblock ~-4 ~ ~4 xmasjolly26:gingerbread_block
					setblock ~-2 ~ ~4 xmasjolly26:gingerbread_door[half=lower]
					setblock ~-2 ~1 ~4 xmasjolly26:gingerbread_door[half=upper]
					setblock ~ ~ ~4 xmasjolly26:gingerbread_fence
					setblock ~2 ~ ~4 xmasjolly26:gingerbread_stairs
					setblock ~4 ~ ~4 xmasjolly26:gingerbread_slab
					setblock ~6 ~ ~4 xmasjolly26:gingerbread_trapdoor
					fill ~-5 ~ ~9 ~5 ~3 ~9 minecraft:spruce_planks
					fill ~-5 ~3 ~7 ~5 ~3 ~8 minecraft:spruce_planks
					setblock ~-4 ~1 ~8 xmasjolly26:fairy_lights[facing=north]
					setblock ~-2 ~ ~8 xmasjolly26:red_ornament
					setblock ~ ~2 ~8 xmasjolly26:gold_ornament[hanging=true]
					setblock ~2 ~ ~8 xmasjolly26:snowglobe
					fill ~4 ~ ~7 ~6 ~ ~8 xmasjolly26:gumdrop_block
					fill ~4 ~0 ~11 ~6 ~4 ~11 minecraft:spruce_planks
					setblock ~5 ~ ~12 minecraft:powder_snow
					give @s xmasjolly26:piping_bag
					give @s xmasjolly26:fairy_lights 8
					give @s xmasjolly26:red_ornament 4
					give @s xmasjolly26:green_ornament 4
					give @s xmasjolly26:blue_ornament 4
					give @s xmasjolly26:gold_ornament 4
					give @s xmasjolly26:snowglobe
					give @s xmasjolly26:garland 8
					give @s xmasjolly26:gumdrop_block 8
					give @s xmasjolly26:candy_cane 8
					give @s xmasjolly26:hot_cocoa 3
					give @s xmasjolly26:spiced_cocoa 3
					""",
			"Use the Piping Bag repeatedly on each gingerbread shape. Check all icing states and both halves of the door.",
			"Try lights on the wall, standing and hanging ornaments under the eaves, the Snowglobe, and jumping onto Gumdrop Blocks.",
			"Place garland horizontally and vertically. Compare snowglobe snowfall in the open and beneath the eaves, including through the clear top.",
			"Eat Candy Cane for Speed. Get chilled in the powder snow behind the right-hand column, then compare Hot Cocoa and Spiced Cocoa."
	),
	ADVENT(
			"Advent gating, North Pole Compass and Solstice Blizzards",
			"""
					fill ~-8 ~-1 ~5 ~7 ~-1 ~20 minecraft:snow_block
					fillbiome ~-8 ~-2 ~-4 ~7 ~8 ~20 minecraft:ice_spikes
					place template xmasjolly26:north_pole_outpost ~-6 ~-1 ~6
					setblock ~-3 ~ ~2 xmasjolly26:toymakers_workbench
					setblock ~1 ~-2 ~2 minecraft:stone
					setblock ~1 ~-1 ~2 minecraft:water
					give @s xmasjolly26:north_pole_compass
					give @s xmasjolly26:permafrost_ore
					give @s xmasjolly26:peppermint_shard
					give @s xmasjolly26:north_star_staff
					""",
			"Try /christmas day 0, 3, 4, 8, 13 and auto. Check item tooltips and compare workbench access on days 3 and 4.",
			"Set day 9 and /time set 1000. Stand by the water beside spawn to see snow particles and freezing. Sneak-use the staff on day 13 to calm the storm.",
			"Visit the outpost on day 10 and try the Golden Present. Set day 11, follow the compass back, and check the two elves, sentinel and unlocked loot.",
			"Optionally save and reopen this world from Singleplayer to verify that the day override persists."
	),
	TREE(
			"Deluxe Christmas Tree",
			"""
					fill ~-9 ~-1 ~-3 ~9 ~-1 ~15 minecraft:snow_block
					fill ~-2 ~-1 ~-1 ~2 ~-1 ~10 minecraft:spruce_planks
					fill ~-6 ~-1 ~4 ~-2 ~-1 ~9 minecraft:spruce_planks
					fill ~2 ~-1 ~4 ~6 ~-1 ~9 minecraft:spruce_planks
					setblock ~-4 ~ ~6 xmasjolly26:christmas_tree[tier=0,north=1,east=2,south=3,west=4] strict
					setblock ~-4 ~1 ~6 xmasjolly26:christmas_tree[tier=1,north=3,east=4,south=1,west=2] strict
					setblock ~-4 ~2 ~6 xmasjolly26:christmas_tree[tier=2,north=4,east=1,south=2,west=3] strict
					setblock ~-5 ~ ~5 xmasjolly26:red_present
					setblock ~-3 ~ ~7 xmasjolly26:golden_present
					setblock ~-7 ~ ~5 minecraft:lantern
					setblock ~7 ~ ~5 minecraft:lantern
					fill ~-9 ~ ~12 ~-9 ~3 ~12 minecraft:spruce_log
					fill ~9 ~ ~12 ~9 ~3 ~12 minecraft:spruce_log
					fill ~-8 ~3 ~12 ~8 ~3 ~12 minecraft:spruce_planks
					setblock ~2 ~ ~2 minecraft:crafting_table
					setblock ~3 ~ ~2 minecraft:chest[facing=north]
					item replace block ~3 ~ ~2 container.18 with minecraft:string 64
					item replace block ~3 ~ ~2 container.19 with minecraft:glass 64
					item replace block ~3 ~ ~2 container.20 with minecraft:gold_nugget 16
					give @s xmasjolly26:christmas_tree 8
					give @s xmasjolly26:gold_ornament 32
					setblock ~8 ~2 ~12 xmasjolly26:gold_ornament[hanging=true]
					""" + ornamentSupplies(),
			"Place a tree on the open pad. Press E for all 17 ornaments. The back beam shows each hanging color.",
			"Right-click each tier up to four times per side. Use empty slot 9 to take the last ornament back. Stand nearby for Cozy.",
			"The chest has crafting supplies. Stack string, glass and dye vertically. Use a gold nugget for gold. Mix any non-gold ornament with dye to recolor it.",
			"Break one tier of your tree in Survival. Check that the whole tree comes down and drops one tree item and its remaining ornaments."
	),
	ARRIVAL(
			"Santa’s offering and arrival recovery",
			"""
					setblock ~-2 ~ ~8 xmasjolly26:chimney
					setblock ~2 ~ ~8 xmasjolly26:fireplace_brick
					setblock ~ ~ ~10 minecraft:spruce_leaves[persistent=true]
					setblock ~ ~1 ~10 xmasjolly26:star_tree_topper
					setblock ~-1 ~ ~10 xmasjolly26:red_ornament
					setblock ~1 ~ ~10 minecraft:spruce_planks
					setblock ~1 ~ ~9 xmasjolly26:fairy_lights[facing=north]
					setblock ~ ~-1 ~8 minecraft:gold_block
					setblock ~3 ~-1 ~9 minecraft:emerald_block
					give @s xmasjolly26:milk_and_cookies 4
					give @s xmasjolly26:red_ornament 2
					""",
			"Place the plate on the gold marker while it is daytime on Day 12. Check the rejection message, then pick it back up.",
			"Use the Midnight shortcut and place the plate again. Check that Santa’s milk and cookies are ready.",
			"Remove the red ornament and switch to Day 13. Wait a few seconds within 24 blocks. Record the feedback while the plate is still there.",
			"Restore the ornament. Check Santa appears above the emerald marker, the plate disappears once, and the arrival message and laugh play. For a second run, cover the emerald marker with a roof and record where Santa actually appears."
	),
	SHARED(
			"Shared presents, sleighs and per-player wishes",
			"""
					setblock ~-4 ~ ~4 minecraft:anvil
					setblock ~-5 ~ ~4 xmasjolly26:red_present{recipient:"QA_Other_Player"}
					setblock ~ ~ ~3 minecraft:chest
					item replace block ~ ~ ~3 container.0 with xmasjolly26:green_present 4
					item replace block ~ ~ ~3 container.1 with minecraft:golden_carrot 4
					item replace block ~ ~ ~3 container.2 with xmasjolly26:reindeer_harness 4
					item replace block ~ ~ ~3 container.3 with minecraft:shears
					item replace block ~ ~ ~3 container.4 with minecraft:shears
					item replace block ~ ~ ~3 container.5 with xmasjolly26:gift_sack
					item replace block ~ ~ ~3 container.6 with minecraft:cookie 8
					summon xmasjolly26:sleigh ~0.5 ~ ~10.5
					summon xmasjolly26:reindeer ~-3.5 ~ ~10.5 {NoAI:1b,advent_red_nose:0b}
					summon xmasjolly26:reindeer ~3.5 ~ ~10.5 {NoAI:1b,advent_red_nose:1b}
					summon xmasjolly26:santa ~0.5 ~ ~20.5 {NoAI:1b,PersistenceRequired:1b}
					""",
			"Bring a second player with /qa return. Each player can use /qa levels for the anvil. Player A names one present for B and another for a valid-looking typo. Try both gifts as both players. Record lock feedback and whether the contents stay put.",
			"Each player tames one deer. Hitch A’s deer first, then B’s. Have A try shears while both deer are hitched, then let B unhitch and A retry. Check which deer and harness are returned.",
			"Install the sack as A and put cookies inside. B opens it and tries taking or moving a stack while A has it open. Repeat with a third account if available, and compare what each viewer sees.",
			"Both players open a wish draft at the same time. Have A claim, relog, and try again while B’s draft is open. Check B can still claim once and that each reward goes to the right player."
	),
	AUTOMATION(
			"Gift Wrapper automation and concurrent viewers",
			"""
					setblock ~ ~ ~8 xmasjolly26:gift_wrapper
					setblock ~ ~1 ~8 minecraft:hopper[facing=down]
					setblock ~ ~2 ~8 minecraft:chest
					setblock ~ ~-1 ~8 minecraft:hopper[facing=down]
					setblock ~ ~-2 ~8 minecraft:chest
					fill ~-1 ~-2 ~7 ~1 ~-1 ~7 minecraft:air
					fill ~-1 ~-1 ~6 ~1 ~-1 ~6 minecraft:air
					setblock ~2 ~ ~8 minecraft:stone
					setblock ~1 ~ ~8 minecraft:lever[face=wall,facing=west,powered=false]
					setblock ~-3 ~ ~4 minecraft:chest
					item replace block ~-3 ~ ~4 container.0 with minecraft:cookie 16
					item replace block ~-3 ~ ~4 container.1 with xmasjolly26:gold_wrapping_paper 8
					item replace block ~-3 ~ ~4 container.2 with minecraft:shulker_box
					""",
			"The front-left chest holds supplies. Feed cookies and paper into the upper chest with the lever off. Verify input routing and that no gift is produced.",
			"Switch the lever on and check the lower chest for a Golden Present. Open it and compare its contents and paper usage with the input. Try a filled shulker box and record whether the hopper or screen accepts it.",
			"With the lever off, feed more supplies. A opens the wrapper, B switches power on and opens the wrapper too. A closes first. Check the lower chest before and after B closes, and report when wrapping resumed.",
			"With power off, feed one stack of cookies and two papers. Open both screens and click Wrap gift at almost the same time. Check for exactly one gift in the output chest and one paper left."
	),
	ROLLOVER(
			"Connected-client Advent unlocks",
			"""
					setblock ~-2 ~ ~4 minecraft:crafting_table
					setblock ~2 ~ ~4 xmasjolly26:toymakers_workbench
					setblock ~ ~ ~3 minecraft:chest
					item replace block ~ ~ ~3 container.0 with xmasjolly26:permafrost_ore 16
					item replace block ~ ~ ~3 container.1 with xmasjolly26:peppermint_shard 16
					item replace block ~ ~ ~3 container.2 with xmasjolly26:milk_and_cookies 2
					""",
			"Start on Day 3. A keeps the inventory open with a seasonal item; B uses the Day 4 shortcut. Check the tooltip updates without reconnecting and the workbench opens.",
			"Compare recipe visibility and actual crafting on both sides of the Cryo unlock. Have one player keep the workbench open while the other changes between Day 7 and Day 8.",
			"Reconnect B and compare their day and tooltips with A. Reopen the saved world and check the override survives.",
			"For the actual wall-clock test, use Auto, leave A connected across midnight Eastern during the event and have B join just after midnight. Compare /christmas day, tooltips, recipes and server acceptance with the menus already open."
	),
	FLYBY(
			"Santa’s sleigh flyby",
			"""
					fill ~-26 ~-1 ~-4 ~26 ~-1 ~35 minecraft:snow_block
					tp @s ~0.5 ~ ~0.5 0 -24
					""",
			"Watch the sky ahead. Santa flies in from the right after six seconds.",
			"Check that Rudolph leads four pairs of named reindeer and that Santa's roll call appears in chat. Collect the six Golden Presents tossed toward you. Use /qa flyby to replay."
	),
	PLAYGROUND("Christmas Playground", "");

	private static String ornamentSupplies() {
		var commands = new StringBuilder();
		int i = 0;
		for (DyeColor dye : DyeColor.values()) {
			String color = dye.getName();
			String slot = i < 6 ? "hotbar." + (i + 2) : "inventory." + (i - 6);
			commands.append("item replace entity @s " + slot + " with xmasjolly26:" + color + "_ornament 32\n");
			commands.append("item replace block ~3 ~ ~2 container." + i + " with minecraft:" + color + "_dye 16\n");
			commands.append("setblock ~" + (i - 8) + " ~2 ~12 xmasjolly26:" + color + "_ornament[hanging=true]\n");
			i++;
		}
		return commands.toString();
	}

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

	String worldName() {
		return "Christmas QA " + (ordinal() + 1) + " - " + title;
	}

	BlockPos origin(long seed) {
		if (this == PLAYGROUND) return ADVENT.origin(seed).offset(-40, 0, -48);
		if (this != ADVENT) return new BlockPos(0, 100, 0);
		RandomSource random = RandomSource.create(seed);
		return new BlockPos(random.nextInt(8) * 16 + 8, 100, random.nextInt(8) * 16 + 8 - 12);
	}

	void install(ServerLevel level, ServerPlayer player, BlockPos origin, boolean configureWorld) {
		if (this == PLAYGROUND) {
			ManualQaPlayground.install(level, player, origin, configureWorld);
			return;
		}
		load(level, origin, this == FLYBY ? 26 : 12);
		Stream<String> arenaCommands = Stream.of(PLATFORM, POSITION_PLAYER, commands).flatMap(String::lines);
		Stream<String> settings = WORLD_SETTINGS.lines().map(command -> {
			if (command.equals("christmas day 13") && this == ARRIVAL) return "christmas day 12";
			if (command.equals("christmas day 13") && this == ROLLOVER) return "christmas day 3";
			return command;
		});
		run(level, player, origin, configureWorld ? Stream.concat(settings, arenaCommands) : arenaCommands);
	}

	static void load(ServerLevel level, BlockPos origin, int radius) {
		for (int x = (origin.getX() - radius) >> 4; x <= (origin.getX() + radius) >> 4; x++) {
			for (int z = (origin.getZ() - 12) >> 4; z <= (origin.getZ() + 35) >> 4; z++) {
				level.getChunk(x, z);
			}
		}
	}

	void run(ServerLevel level, ServerPlayer player, BlockPos origin, Stream<String> setup) {
		run(level, player, origin, setup, false);
	}

	// The playground lays a shared floor first, so a scene's own floor fill may change nothing.
	void run(ServerLevel level, ServerPlayer player, BlockPos origin, Stream<String> setup, boolean allowEmptyFills) {
		MinecraftServer server = level.getServer();
		CommandSourceStack source = server.createCommandSourceStack().withEntity(player).withLevel(level)
				.withPosition(Vec3.atLowerCornerOf(origin)).withSuppressedOutput();
		for (String command : setup.toList()) {
			boolean[] success = new boolean[1];
			server.getCommands().performPrefixedCommand(source.withCallback((ok, result) -> success[0] = ok), command);
			if (!success[0] && !(allowEmptyFills && command.startsWith("fill "))) throw new IllegalStateException(title + " setup failed at: " + command);
		}
	}
}
