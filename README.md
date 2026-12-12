# Christmas

A festive Fabric mod for Minecraft **26.4**: treats, decorations, presents, elves, reindeer and a Krampus boss.

## Versions

The `26.3` branch contains the Minecraft 26.3 version.

| | Version |
|---|---|
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.3+26.4 |
| Fabric Loom | 1.19.7 |
| Gradle | 9.8.2 |
| Java | 25 |

Since 26.1 the game ships unobfuscated, so the code uses Mojang's own names and there are no mappings.

## Building

```
./gradlew build
```

The jar lands in `build/libs/christmas-mod-1.0.0+26.4.jar`. `build` also starts a headless game-test server and runs the tests in `src/gametest` (mobs spawn, presents keep and drop items, hot cocoa thaws, candy cane gives Speed, every recipe loads, reindeer take saddles). The GitHub Actions workflow in `.github/workflows/build.yml` does the same on every push and uploads the jar.

To play in a dev client: `./gradlew runClient`.

## What's in it

### Food
- **Candy cane:** 2 sugar + red dye (shapeless). Gives Speed I for 10 seconds. Always edible.
- **Hot cocoa:** cocoa beans + milk bucket + bowl (shapeless). Clears freezing and gives Regeneration I for 10 seconds. Leaves the bowl.
- **Gingerbread cookie:** 2 wheat + sugar + honey bottle (shapeless) makes 4.

### Blocks
- **Ornaments** (red, green, blue, gold): string on top, glass in the middle, dye below. Placeable on the ground or hanging from a ceiling like a lantern, and glow faintly (light 6).
- **Presents** (red, green, blue): paper, dye and a chest (`PDP / DCD / PDP`). Hold 27 slots of items, like a chest. Opening one bursts it into confetti with a jingle. Breaking one drops what's inside.
- **Gingerbread block:** 4 cookies in a square. Plus **gingerbread stairs** (6 blocks makes 4) and **slabs** (3 blocks makes 6).
- **Fairy lights:** 3 glowstone dust + 3 string + 3 of any dye makes 3. A thin strand that hangs flat on a wall, like a ladder, and gives light 10.

### Mobs
- **Elf:** spawns in snowy biomes, but only inside villages. Hand it an emerald and it gives you a random treat: 4 candy canes, 4 cookies, a hot cocoa, 4 fairy lights or 2 ornaments. Drops 0-2 candy canes.
- **Reindeer:** herds of 2-4 in snowy biomes. Tame it by feeding carrots (1 in 3 chance each, golden carrots always work), then saddle and ride it like a horse. Carrots heal it and golden carrots breed it. Drops 1-2 antlers.
- **Krampus:** a rare boss (200 health, 8 armor, red boss bar) that spawns in the dark in snowy biomes. Its hits slow and chill you. Drops 2-3 Krampus chains and some coal.

### Gear
- **Frost sword:** 2 Krampus chains over a stick. Between diamond and netherite (1800 durability). Hits slow the target and chill it. Repaired with Krampus chains.
- **Sleigh:** `A A / PWP / PPP` with antlers, any planks and red wool. Rides like a boat, glides fast over snow and slides on ice.

Spawn eggs for all three mobs are in the Christmas creative tab.

## Holiday exploration

Start at an elf in a snowy village or a holiday village. Right-click with an empty hand for directions, or give an emerald for the usual treat trade.

| Activity | How to play |
| --- | --- |
| Santa's Lost Sack | Give an elf a blank map. Follow the red X to a sleigh wreck on a frozen river, then follow the scattered presents. Use the elf's map on the wreck's barrel and return the sack to an elf for a Sleigh Bell. |
| Gingerbread Cabins | Look for small cabins in snowy taigas and groves. Use the bed, check the barrel for cocoa and an explorer map, and look under the stairs for a hidden present. |
| Frozen Lake Sleigh Runs | Ride a sleigh through the first lit gate to start. Pass all five gates in order within 100 seconds to earn a banner. Both riders earn one in co-op, and the passenger gets directions to call out. The supplies barrel has a sleigh. |
| Krampus's Hideout | Follow the coal and dropped ornaments into the mountain hideout. Ring its bell to summon Krampus and defeat him for a filled Stolen Present. |
| Village Tree Lighting | Find the big spruce in a holiday village. Use one red, green, blue, and gold ornament on the bell to light the star and leave a filled present under the tree. |
| Reindeer Rescue | Show an elf a compass to get a map to the reindeer pen. Open the gate and lead the reindeer to an elf with a carrot or lead. Show the elf a carrot with the reindeer close by to earn a Festive Harness. |
| Christmas Post Office | Give an elf paper to get an addressed parcel and an explorer map. Deliver it to an elf or villager at the marked snowy village for emeralds, cookies, and another stop when one is within reach. |

Use a Sleigh Bell or Festive Harness on your own tamed reindeer to equip it. Sneak and right-click empty-handed to remove the accessory. The saddle has its own slot.

Landmarks appear as you explore newly generated Overworld chunks. In a world that has already been explored, travel beyond the existing terrain to find them.

## Choices I made where the feature list didn't say

- Recipe outputs: candy cane, hot cocoa, ornament and present make 1 each. Fairy lights make 3, stairs 4, slabs 6.
- Ornaments come in four colors (red, green, blue, gold) and presents in three (red, green, blue). The colors use red, green, blue and yellow dye.
- The elf's trade is a right-click gift for one emerald, rather than a full villager trading screen.
- Krampus rarity: spawn weight 3 in snowy biomes plus an extra 1-in-6 roll. It needs darkness like any monster, so it mostly shows up at night, and it never spawns on Peaceful.
- The Frost sword and Sleigh recipes are my own, since the list only said what they're made from.
- License: MIT.

## Assets

All textures, models and the two sounds (present pop, elf jingle) are original. They're generated by the Python scripts in `tools/` (needs Pillow and numpy, plus ffmpeg for the sounds):

```
cd tools
python3 gen_entities.py   # mob models (Java) and mob textures
python3 gen_sleigh.py     # sleigh texture
python3 gen_assets.py     # item/block textures, models, blockstates, recipes, loot, tags, lang
python3 gen_sounds.py     # .ogg sounds
python3 gen_exploration.py # landmark templates and worldgen data (after a Gradle build has downloaded Minecraft)
```
