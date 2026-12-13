package net.christmasmc.christmas.test;

import static net.christmasmc.christmas.test.ManualQaScene.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.christmasmc.christmas.ChristmasMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

final class ManualQaPlayground {
	// Each row runs west to east. The tree is home, with the outpost at its seeded position.
	record Stop(String name, ManualQaScene scene, String extra, String... steps) {
		Stop(String name, ManualQaScene scene) {
			this(name, scene, "", scene.steps);
		}

		BlockPos at(BlockPos home) {
			int i = STOPS.indexOf(this);
			return home.offset((i % 5 - 2) * 40, 0, (i / 5 - 1) * 48);
		}
	}

	static final List<Stop> STOPS = List.of(
			new Stop("Hideout", PLAYGROUND, "place template xmasjolly26:krampus_hideout ~-7 ~-1 ~4",
					"Ring the bell inside to challenge Krampus. Defeat him for a Stolen Present."),
			new Stop("Helpers", HELPERS),
			new Stop("Flyby", FLYBY, "", "Use /qa flyby to launch Santa. Follow the trail for four gifts."),
			new Stop("Reindeer", REINDEER),
			new Stop("Sleigh", SLEIGH),
			new Stop("Wrapping", AUTOMATION),
			new Stop("Presents", PRESENTS),
			new Stop("Tree", TREE),
			new Stop("Workshop", WORKSHOP),
			new Stop("Rescue", PLAYGROUND, "place template xmasjolly26:reindeer_rescue ~-6 ~-1 ~4\ngive @s minecraft:lead 2\ngive @s minecraft:carrot 8",
					"Lead the stranded deer west to the workshop. Show an elf a carrot for a Festive Harness."),
			new Stop("Shared", SHARED),
			new Stop("Decor", DECOR, "place template xmasjolly26:gingerbread_cabin ~-4 ~-1 ~18",
					"Try icing, decorations, treats and powder snow. Look behind the cabin stairs for a hidden present."),
			new Stop("Santa", SANTA),
			new Stop("Outpost", ADVENT, """
					fill ~5 ~ ~2 ~8 ~1 ~2 xmasjolly26:peppermint_ore
					fill ~5 ~ ~4 ~8 ~1 ~4 xmasjolly26:permafrost_ore
					give @s minecraft:iron_pickaxe
					""", ADVENT.steps),
			new Stop("Wreck", PLAYGROUND, "place template xmasjolly26:sleigh_wreck ~-7 ~-1 ~5",
					"Use the supplied map on the barrel in the wreck. Return the Lost Sack to an elf."),
			new Stop("Combat", COMBAT),
			new Stop("Rollover", ROLLOVER),
			new Stop("Arrival", ARRIVAL),
			new Stop("Village", PLAYGROUND, """
					place template xmasjolly26:holiday_village ~-12 ~-1 ~5
					give @s xmasjolly26:red_ornament 2
					give @s xmasjolly26:green_ornament 2
					give @s xmasjolly26:blue_ornament 2
					give @s xmasjolly26:gold_ornament 2
					""", "Use all four ornaments on the village bell. Deliver the parcel to the village elf."),
			new Stop("Race", PLAYGROUND, """
					place template xmasjolly26:frozen_lake_run ~-18 ~-1 ~-10
					summon xmasjolly26:sleigh ~-9.5 ~ ~30.5 {Rotation:[180f,0f]}
					""", "Start at the blue gift on the south end. Drive north through the first gate, then follow the lights."));

	static Stop stop(ManualQaScene scene) {
		return STOPS.stream().filter(s -> s.scene == scene).findFirst().orElseThrow();
	}

	static void install(ServerLevel level, ServerPlayer player, BlockPos home, boolean configure) {
		if (configure) PLAYGROUND.run(level, player, home, WORLD_SETTINGS.lines());
		for (Stop stop : STOPS) {
			BlockPos pos = stop.at(home);
			load(level, pos, 20);
			var commands = new ArrayList<String>();
			commands.add("fill ~-20 ~-1 ~-12 ~19 ~-1 ~35 minecraft:snow_block");
			commands.add("fill ~-20 ~-1 ~-5 ~19 ~-1 ~-3 minecraft:spruce_planks");
			commands.add("fill ~-2 ~-1 ~-2 ~2 ~-1 ~1 minecraft:spruce_planks");
			if (stop.scene == SLEIGH) commands.add("fill ~-8 ~-1 ~2 ~8 ~-1 ~3 minecraft:stone");
			var supplies = new ArrayList<String>();
			// Keep the individual scenes' inventory kits local, including the tree's fixed slots.
			for (String line : (stop.scene.commands + "\n" + stop.extra).lines().toList()) {
				if (line.startsWith("give @s ")) supplies.add(line.substring(8));
				else if (line.startsWith("item replace entity @s ")) supplies.add(line.split(" with ")[1]);
				else if (!line.isBlank() && !line.startsWith("tp ") && !line.startsWith("experience ")
						&& stop.scene != FLYBY) commands.add(line);
			}
			commands.add("setblock ~-3 ~ ~ minecraft:barrel[facing=up]");
			commands.add("setblock ~-3 ~1 ~ minecraft:spruce_sign[rotation=8]{front_text:{messages:['Christmas QA','"
					+ stop.name + "','Supplies below','/qa']}}");
			commands.add("setblock ~3 ~ ~ minecraft:spruce_fence");
			commands.add("setblock ~3 ~1 ~ minecraft:lantern");
			stop.scene.run(level, player, pos, commands.stream(), true);
			Container barrel = (Container) level.getBlockEntity(pos.west(3));
			int slot = 0;
			for (String supply : supplies) {
				String[] parts = supply.split(" ");
				var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(parts[0]));
				int count = parts.length == 2 ? Integer.parseInt(parts[1]) : 1;
				while (count > 0) {
					var stack = new ItemStack(item);
					stack.setCount(Math.min(count, stack.getMaxStackSize()));
					barrel.setItem(slot++, stack);
					count -= stack.getCount();
				}
			}
		}
		// Placed templates aren't indexed by /locate in a flat world. Supply local quest routes.
		for (Stop stop : STOPS) {
			if (!stop.name.equals("Village") && !stop.name.equals("Wreck")) continue;
			var pos = stop.at(home);
			boolean wreck = stop.name.equals("Wreck");
			String item = wreck ? "minecraft:filled_map" : "xmasjolly26:christmas_parcel";
			String route = wreck ? "lost_sack" : "post";
			PLAYGROUND.run(level, player, pos, Stream.of("item replace block ~-3 ~ ~ container.8 with " + item
					+ "[minecraft:custom_data={holiday_route:'" + route + "',destination:" + pos.asLong()
					+ "L,departure:" + home.asLong() + "L}]"));
		}
		// Full registry stock, including items that no individual scene hands out.
		int index = 0;
		for (var item : BuiltInRegistries.ITEM) {
			if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ChristmasMod.MOD_ID)) continue;
			int x = 5 + index / 27;
			if (index % 27 == 0) PLAYGROUND.run(level, player, home,
					Stream.of("setblock ~" + x + " ~ ~ minecraft:barrel[facing=up]"));
			var stack = new ItemStack(item);
			stack.setCount(stack.getMaxStackSize());
			((Container) level.getBlockEntity(home.east(x))).setItem(index++ % 27, stack);
		}
		PLAYGROUND.run(level, player, home, Stream.concat(POSITION_PLAYER.lines(),
				Stream.of("experience set @s 20 levels", "give @s minecraft:cooked_beef 32")));
	}
}
