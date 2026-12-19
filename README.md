# Christmas

A festive Fabric mod for Minecraft **26.4.1**: treats, decorations, presents, elves, reindeer and a Krampus boss.

**Upgrading an existing world?** Back it up before switching to `xmasjolly26`. This release changes the mod ID from `christmas` and does not migrate saved blocks, items or entities. The `/christmas day` command stays the same.

## Deluxe Christmas Tree

On Advent day 2, craft a tree with a Star Tree Topper in the top center, Fairy Lights in the middle and a spruce log in the bottom center. Fill the remaining four slots in the middle and bottom rows with spruce leaves. You can also use `/give @s xmasjolly26:christmas_tree`.

Place the tree on a solid floor with three clear blocks above it. Right-click any side of any tier with any of the 17 ornaments. Each click adds one ornament. Mix up to four colors on each face, for **48 ornaments** across three tiers. The first ornament activates Cozy. Right-click with an empty hand to take back the last ornament you added to that face. Breaking any tier in Survival drops the tree and its remaining ornaments.

## December 19–25 Advent event

Day 1 starts December 19, 2026 at 10 a.m. Eastern. Days 2–7 open at midnight Eastern on December 20–25. Unlocks accumulate and stay open after Christmas Day. Use `/christmas day` to see the active day. Operators can use `/christmas day 0` through `/christmas day 7` to rehearse or hold the event, then `/christmas day auto` to restore the calendar. An override is saved with the world.

#### Moving or skipping the schedule

The first time a server or world starts, the mod writes `config/xmasjolly26.properties` with the schedule above. Edit it and restart to change the schedule:

```properties
# daily = one door a day from start_date. all_open = all 7 days open now, dates ignored.
mode=daily
# Day 1 opens on start_date at start_hour. Each later day opens at midnight.
start_date=2026-12-19
start_hour=10
timezone=America/New_York
# The day each calendar door opens on (0-7). door.1 through door.7 start on their own day.
door.1=1
door.5=5
```

- To launch later, set `start_date` to your launch day. Everything stays closed until then, then opens one day at a time. Sealed presents, recipes, ores, landmarks, the wish list and Santa's visits all follow it, and lock messages show the shifted dates.
- To drop the one-door-a-day gating, set `mode=all_open`. Every day's content is open at once.
- A saved `/christmas day` override still wins over the file. Run `/christmas day auto` to go back to the file's schedule.
- To choose which features come on which day, move a calendar door. Each door is one row of the calendar (door 1 is First Frost & Gingerbread, door 5 is Blizzards & Krampus, door 7 is Santa Claus Arrives), and everything in it moves together: recipes, mobs, landmark residents and challenges, sealed presents, loot and advancements. Several doors can share a day, and day 0 opens a door from the start.
  - `/christmas door` lists each door and the day it opens.
  - `/christmas door 5 2` (operators) opens Krampus and the blizzards on day 2. It applies at once and is saved to the file as `door.5=2`.
  - `/christmas door reset` (operators) puts every door back on its own day.
- If a value can't be read, the server logs an error and uses the default schedule. When there is no file yet, the JVM properties `-Dchristmas.year=2026` and `-Dchristmas.timezone=America/New_York` set the defaults it is written with.

[Portrait server calendar](assets/mcjolly-advent-calendar.png) · [Landscape server calendar](assets/mcjolly-advent-calendar-alternate.png)

- At the Toymaker’s Workbench, put Peppermint Shards in the catalyst slot. Each advanced craft consumes one shard.
- The Gift Wrapper previews the present that matches your wrapping paper. Put a sheet in the paper slot to choose a color. If the slot is empty, **Wrap gift** uses the first wrapping paper in your inventory.
- In the Gift Wrapper, enter a Minecraft username before clicking **Wrap gift** to lock the placed present to that player. Leave the name blank or use a label with spaces for a public gift. Anvils still work too.
- For redstone wrapping, put Wrapping Paper in the paper slot, close the menu and press a button. The wrapper packs the entire grid into one unnamed present in the paper’s color using one sheet. Hoppers feed gifts into slot 1 and paper into slot 3, and extract the result from slot 2 below.
- Use a harness on a tamed reindeer you own, then use it on the sleigh. A sleigh pulls up to nine reindeer, as many as Santa's own team. A red-nosed reindeer leads out front, whatever the hitch order, while the rest run in pairs. Sneak-click the sleigh to open an attached Gift Sack. Sneak-click with shears to unhitch the most recently hitched reindeer.
- The first two reindeer each add 45% to speed on snow and ice. Each one after that adds 8%, so a full team of nine adds 146%.
- Feed a **tamed** reindeer one Starlight Carrot for a permanent boost to running and jumping. The first two upgraded reindeer each add 25% to sleigh acceleration and top speed on land and to forward flight speed. Each one after that adds 5%, so a fully upgraded team of nine adds 85%. Craft one with a golden carrot, Peppermint Shard, glowstone dust and Winter Spice in any arrangement.
- Apply Stardust to a sleigh with a red-nosed reindeer. Hold jump to take off and climb, look up or down to set your pitch, and hold back to descend. Santa’s outfit boosts flight speed.
- After dark on Christmas Eve, place the milk-and-cookies plate within five blocks of a Chimney, Fireplace Brick and Cozy spruce. Return on Christmas Day to meet Santa. Leave three blocks of headroom for him.
- Santa greets each visitor by name and hands out a candy cane or gingerbread cookie, at most once every two minutes per player. Every ten seconds he gives nearby players Regeneration and heals nearby reindeer and elves. He rings his bell to knock back monsters within five blocks. Anyone who hits him gets a lump of Cursed Coal.
- On Advent Day 7, stand under open sky in any Overworld biome for a 1-in-90 chance each second of Santa flying by. Rudolph leads Dasher, Dancer, Prancer, Vixen, Comet, Cupid, Donner and Blitzen. Santa calls the roll from *A Visit from St. Nicholas* and tosses six Golden Presents toward the nearest player below. Each player can trigger one flight per Minecraft day, resetting at dawn. Milk and cookies count separately.

### Holiday exploration

All seven landmarks and both ores generate with snowy Overworld terrain, even on day 0. On an older save, explore beyond previously generated chunks once to find new sites. You can return to the same places for every unlock. The North Pole Compass also remembers outposts from earlier versions.

Beds and supply barrels are available immediately. Special presents show their opening date if you try them early. They keep their loot through early visits and resist mining, explosions and hoppers while sealed. Each site's special present is shared and pays out once. Ore blocks can be mined early, but only drop resources once unlocked.

| Opens | What to do |
|---|---|
| Dec 19 · Day 1 | Mine Peppermint Ore in snowy biomes for crystals. |
| Dec 19 · Day 1 | Check behind the stairs in gingerbread cabins for a hidden green present. The barrel may hold a map to another landmark. |
| Dec 20 · Day 2 | Use red, green, blue and gold ornaments on the holiday village bell to light the tree and earn a gift. |
| Dec 20 · Day 2 | The village elf arrives. Give an elf paper for a parcel and deliver it to an elf or villager at the marked village. |
| Dec 21 · Day 3 | Show an elf a compass for a rescue map. Lead the stranded reindeer to an elf and show the elf a carrot to earn a Festive Harness. |
| Dec 22 · Day 4 | Open the blue present at a frozen lake and ride through all five gates in order within 100 seconds. Both riders can win a pennant. Give an elf a blank map, use it at the marked sleigh wreck’s barrel and return the Lost Sack for a Sleigh Bell. |
| Dec 22 · Day 4 | Mine Permafrost Ore in Frozen Peaks and Ice Spikes with an iron pickaxe or better. |
| Dec 23 · Day 5 | Ring the hideout bell to challenge Krampus for a filled Stolen Present. |
| Dec 24 · Day 6 | Visit a North Pole Outpost in Snowy Plains or Ice Spikes to meet two elves and a sentinel and open the Golden Present. |

Use a Sleigh Bell or Festive Harness on your own tamed reindeer. Sneak and interact empty-handed to take it off. The Reindeer Harness for hitching a sleigh is a separate item.

### Santa’s Wish List

On Advent day 7, right-click Santa **empty-handed**. Everyone starts with **500 free stars** for **one list per player per world**. Stars are a spending limit for that list. You don't have to earn them, and unused stars expire when you send the letter.

Choose up to eight different gifts. Search by name or item ID, or scroll through the pages. The first page features late-game gear and things you may struggle to find in a winter world. A **Bee Nest (3 Bees)** comes stocked, and four jungle saplings are enough for a giant tree.

- The number below an item is its price per piece. Hover to see the limit. Click to add one or Shift-click to add the maximum.
- Use + and − to adjust quantities. Shift-click − to remove the whole line.
- Select **Review wish** and check the order. Only **Send to Santa** uses your wish. Closing the screen discards the draft. If an explorer map has no nearby destination, edit the list. If your inventory is full, make space and try again. Neither failure uses your wish.
- Your claim survives death, reconnects and Advent day changes. Santa still trades 16 Workshop Coins for a random relic and a Golden Present separately.

You can also sign a book titled **Wish List**. Write one request per line using item IDs with spaces or underscores, optionally prefixed with a quantity. Santa checks every page and opens an editable list. He takes the signed book on successful delivery in Survival. This example spends exactly 500 stars.

```
elytra
netherite chestplate
mending
4 jungle saplings
bee nest with bees
axolotl bucket
4 diamonds
```

| Gift | Stars each | Maximum |
|---|---:|---:|
| Jungle sapling | 2 | 64 |
| Axolotl bucket | 12 | 1 |
| Diamond | 15 | 32 |
| Bee nest with bees | 20 | 1 |
| Enchanted book Mending | 60 | 1 |
| Netherite ingot | 60 | 8 |
| Elytra | 200 | 1 |
| Dragon egg | 500 | 1 |

The [catalog rules](src/main/java/net/christmasmc/christmas/advent/WishCatalog.java) use enabled vanilla and Christmas items. Creative-only blocks, spawn eggs and arbitrary item components are excluded. Variants include enchanted books, potions, goat horns and firework flight durations. Servers can opt other mods’ survival items in via the `xmasjolly26:extra_wish_items` item tag. The server test suite exports the full value table to `build/run/gameTest/santa-wish-values.csv`.

## Versions

The `26.3` branch contains the Minecraft 26.3 version.

| | Version |
|---|---|
| Minecraft | 26.4.1 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.3+26.4.1 |
| Fabric Loom | 1.19.7 |
| Gradle | 9.8.2 |
| Java | 25 |

Since 26.1 the game ships unobfuscated, so the code uses Mojang's own names and there are no mappings.

## Building

```
./gradlew build
```

The jar lands in `build/libs/christmas-mod-1.0.0+26.4.1.jar`. `build` also runs the headless server tests in `src/gametest`. The GitHub Actions workflow in `.github/workflows/build.yml` does the same on every push and uploads the jar.

Run `./gradlew runClientGameTest` on a machine with a display to play through Advent features in the Minecraft client. The test uses its own world and writes screenshots to `build/run/clientGameTest/screenshots`.

To play in a dev client: `./gradlew runClient`.

## Manual UX test worlds

Run `./gradlew runManualQa -PqaScene=1` to open a fresh Survival world with supplies near spawn. Most scenes start on Advent Day 7. Press **T** to see the checklist and shortcuts, or type `/qa` to bring them back. Use `/qa return` to reach the fixture. Quit Minecraft before launching another scene. Earlier saves are available in the QA client's Singleplayer menu and under `run/manual-qa/saves`.

For one world with everything, run `./gradlew runManualQa -PqaScene=16`. The Christmas Playground lays out every scene, plus the hideout, rescue, wreck, village, frozen-lake race, ores and gingerbread cabin, on a 5×4 grid around the Christmas tree. Each stop has a sign and a supply barrel. The barrels east of spawn hold a full stack of every mod item. Type `/qa` for the clickable stop list, `/qa go <stop>` to travel and see that stop's checklist, and `/qa return` to go back to the tree.

| Scene | What to test |
| --- | --- |
| 1 | Sleigh handling, snow spray, nine-reindeer hitching, red-nosed flight lead, Starlight Carrot speed boosts and Santa gear |
| 2 | Carrot taming, the tamed collar and bell, saddle riding, the one-time Starlight Carrot boost and red-nosed riding effects |
| 3 | Baker and Tinker trades across three levels, daily deliveries and catalyst crafting |
| 4 | Four present colors, recipient locks, the stocking and manual Gift Wrapper controls |
| 5 | Combat tools, the Miracle Bell, Naughtiness and the two Krampus bosses |
| 6 | Nutcracker targeting and the Gingerbread Golem harvest and storage cycle |
| 7 | Santa’s wish catalog, signed letters, coin exchanges and laugh animation |
| 8 | Icing, ornaments, garland, snowglobe clearance, Gumdrop Blocks and drinks |
| 9 | Advent overrides, locked tooltips, the outpost compass and a Solstice Blizzard |
| 10 | Deluxe Christmas Trees, all 17 ornaments, crafting supplies, removal, Cozy and Survival drops |
| 11 | Santa’s Day 6 plate registration, invalid hearth feedback, Day 7 recovery and spawn location |
| 12 | Shared recipient locks, mixed-owner sleigh teams, simultaneous Gift Sack access and per-player wishes |
| 13 | Powered hopper-fed wrapping, rejected inputs, and automation while two players view the wrapper |
| 14 | Live Advent menu and recipe updates, along with reconnect and real midnight checks |
| 15 | Rudolph leads Santa’s nine-reindeer team across the sky after six seconds. Santa calls the roll and tosses six Golden Presents toward you. Use `/qa flyby` to replay. |

Scenes 12–14 work with two modded clients. For a LAN pass, launch the scene as above, open the world to LAN, and have the second player join and use `/qa return`. In scene 12, each player can use `/qa levels` for the anvil.

For a dedicated-server pass, run `./gradlew runManualQaServer -PqaScene=14`. The run uses `run/manual-qa-server`. On first setup, review the generated `eula.txt`, accept the Minecraft EULA there if you agree, and set `level-type=minecraft:flat` and `spawn-protection=0` in `server.properties` before creating the world. Restart the task and join with the same mod and Fabric versions. The first join installs the scene. Use the server console for Advent day changes while a player keeps a screen open. A dedicated QA save is reused on restart. Pass a fresh name with `-PqaWorld=qa-14-retry` for a clean fixture, and use a different save name for each scene.

Use Day 3 → 4 and Day 6 → 7 to rehearse scene 14 at any time. For the real rollover, switch to `christmas day auto` in the console before midnight Eastern during the December event. Record what the connected player sees before and after midnight, then compare it with what the joining player sees. For multiplayer issues, record each player's role, the current Advent day, and what each screen showed.

## What's in it

### Food
- **Candy cane:** 2 sugar + red dye (shapeless). Gives Speed I for 10 seconds. Always edible.
- **Hot cocoa:** cocoa beans + milk bucket + bowl (shapeless). Clears freezing and gives Regeneration I for 10 seconds. Leaves the bowl.
- **Gingerbread cookie:** 2 wheat + sugar + honey bottle (shapeless) makes 4.

### Blocks
- **Ornaments** unlock on Advent day 2. Stack string, a glass block and any dye vertically in a crafting table. Use a gold nugget in place of dye for a metallic gold ornament. Combine any non-gold ornament with a dye in any arrangement to recolor it. Ornaments stand on blocks or hang like lanterns and emit light level 6.
- **Frosted Sugar** is made by mixing sugar with a snowball, ice, an ice ball or an ice crystal. The blue present at the Frozen Lake Run includes two ice crystals.
- **Wrapping paper** comes in all 16 dye colors plus gold. Combine two paper, one Frosted Sugar and one dye or gold ingot in any order to make four matching sheets.
- **Presents** use one matching sheet of wrapping paper, one ribbon and one chest in any order. Dyed presents hold 27 stacks and golden presents hold 54. Opening one releases confetti with a jingle. Breaking one drops what’s inside.
- **Gingerbread block:** 4 cookies in a square. Plus **gingerbread stairs** (6 blocks makes 4) and **slabs** (3 blocks makes 6).
- **Fairy lights:** 3 glowstone dust + 3 string + 3 of any dye makes 3. A thin strand that hangs flat on a wall, like a ladder, and gives light 10.

### Mobs
- **Elf:** spawns in snowy biomes, but only inside villages. Hand it an emerald and it gives you a random treat: 4 candy canes, 4 cookies, a hot cocoa, 4 fairy lights or 2 ornaments. Drops 0-2 candy canes.
- **Reindeer:** herds of 2-4 in snowy biomes. Tame it by feeding carrots (1 in 3 chance each, golden carrots always work), then saddle and ride it like a horse. Carrots heal it and golden carrots breed it. Drops 1-2 antlers.
- **Krampus:** a rare boss (200 health, 8 armor, red boss bar) that spawns in the dark in snowy biomes. Its melee hits apply Slowness and Freezing. Drops 2-3 Krampus chains and some coal.

### Fighting Krampus

Day 5 unlocks Krampus. On Day 7, ring the bell in a **Krampus Rex Arena** to challenge Rex once per arena. Look for blue flames and a crown above the gate in Snowy Plains and Ice Spikes. The ice rings mark five and thirteen blocks from the center. Leave the outer ring to escape Black Mass.

Operators can use `/christmas day 7` and `/locate structure xmasjolly26:krampus_rex_arena`. Use Survival on a non-Peaceful difficulty. To practice away from the arena, use `/summon xmasjolly26:krampus ~ ~ ~9` or `/summon xmasjolly26:krampus_rex ~ ~ ~9`.

Watch the boss bar for the next move. A **green bar** gives you a short opening to attack.

Both bosses inflict **Freezing** with melee hits (4 seconds), Chain Snare (2 seconds), and Hoarfrost (5 seconds). Frost builds while the effect lasts. Drink hot cocoa to thaw immediately. Cozy also thaws you and prevents new Freezing from these attacks.

- **Chain Snare** locks a gold circle under you. Step clear or face Krampus with a raised shield to stagger him.
- **Horn Rush** marks a straight lane. Sidestep and bait him into a wall to earn another opening.
- **Hoarfrost** sends a low wave outward from his raised hoof. Jump as it reaches you. At half health Krampus enters Winter’s Fury and a second stomp follows the first.
- **Winter Guard** marks possible spawn points with icy circles. Krampus calls a Frostbite carrying an Ice Ball and a Stray with a bow. Rex adds a melee Frostbite. Both bosses share a limit of four nearby guards.
- **Coal Rain** drops cursed coal on the red circles. Move diagonally once the three marks expand into a cross. The blasts leave blocks intact.

Rex starts with 350 health and hits for 20 raw melee damage. **Death Knell** alternates between moving outside and inside the gold ring, five blocks from his hooves. **Hellfire** marks a burning cross where you stood. Move diagonally to clear both arms.

At two-thirds and one-third health Rex can start **Black Mass**. Deal 12 damage in three seconds to interrupt him, take cover, or get more than 13 blocks away. Interrupting buys a stagger but the phase change sticks.

- **Phase II** opens with **Crown of Ash** at close range. Stand between the gold rings, four to seven blocks from Rex. Hellfire strikes twice, aiming again after the first blast. Expect triple tolls and double stomps.
- **Midnight** adds a third Hellfire strike, a second rush and a second aimed coal volley. Specials deal 2.25 times their base damage, up from 1.75 at the start and 2 in Phase II.

### Gear
- **Frost sword:** 2 Krampus chains over a stick. Between diamond and netherite (1800 durability). Hits apply Slowness II and Freezing for 3 seconds. Repaired with Krampus chains.
- **Sleigh:** `A A / PWP / PPP` with antlers, any planks and red wool. Seats two. Hold forward to build speed, steer into corners, and hold back to brake or reverse. Press jump to hop over a block. Snow carries your speed, ice lets you drift wider, and rough ground slows you down.

Spawn eggs for all three mobs are in the Christmas creative tab.

## Choices I made where the feature list didn't say

- Recipe outputs: candy cane, hot cocoa, ornament and present make 1 each. Fairy lights make 3, stairs 4, slabs 6.
- Ornaments come in all 16 dye colors plus gold. Deck the Halls still requires red, green, blue and gold ornaments and fairy lights.
- The elf's trade is a right-click gift for one emerald, rather than a full villager trading screen.
- Krampus rarity: spawn weight 3 in snowy biomes plus an extra 1-in-6 roll. It needs darkness like any monster, so it mostly shows up at night, and it never spawns on Peaceful.
- The Frost sword and Sleigh recipes are my own, since the list only said what they're made from.
- License: MIT.

## Assets

Santa’s laugh uses a short excerpt of [SantaClaus_HoHoHo.wav by Bollenator](https://freesound.org/people/Bollenator/sounds/325180/), released under [CC0](https://creativecommons.org/publicdomain/zero/1.0/). The trimmed recording lives in `tools/audio/santa.flac`. The sound generator softens and slows it for in-game playback.

The Python scripts in `tools/` generate the original models, textures and other sounds. They need Pillow and NumPy, plus ffmpeg for audio and Python soundfile if ffmpeg lacks libvorbis.

```
cd tools
python3 gen_entities.py   # mob models (Java) and mob textures
python3 gen_sleigh.py     # sleigh model texture
python3 gen_assets.py     # item/block textures, models, blockstates, recipes, loot, tags, lang
python3 gen_sounds.py     # .ogg sounds
python3 gen_advent.py ~/.gradle/caches/fabric-loom/26.4.1/minecraft-client.jar
python3 gen_exploration.py # landmark templates, worldgen and exploration loot
```
