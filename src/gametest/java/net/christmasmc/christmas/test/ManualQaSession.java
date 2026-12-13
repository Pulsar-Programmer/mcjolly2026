package net.christmasmc.christmas.test;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class ManualQaSession implements ModInitializer {
	private static final SimpleCommandExceptionType INACTIVE =
			new SimpleCommandExceptionType(Component.literal("This command is available in the active QA scene."));
	private ManualQaScene scene;
	private MinecraftServer installedServer;
	private int flybyDelay;

	@Override
	public void onInitialize() {
		String number = System.getProperty("christmas.qa.scene");
		if (number == null) return;
		scene = ManualQaScene.fromNumber(number);
		boolean dedicated = Boolean.getBoolean("christmas.qa.dedicated");
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!active(server, dedicated) || server.getPlayerList().getPlayers().isEmpty()) return;
			if (installedServer == server) {
				if (flybyDelay > 0 && --flybyDelay == 0) flyby(server.getPlayerList().getPlayers().getFirst());
				return;
			}
			flybyDelay = 0;
			installedServer = server;
			var player = server.getPlayerList().getPlayers().getFirst();
			var level = server.overworld();
			// Reopening a save keeps the fixture and any player changes.
			if (level.getScoreboard().getObjective("qa_fixture") != null) return;
			scene.install(level, player, scene.origin(level.getSeed()), true);
			run(server.createCommandSourceStack(), "scoreboard objectives add qa_fixture dummy");
			showChecklist(player);
			if (scene == ManualQaScene.FLYBY) flybyDelay = 120;
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (active(server, dedicated)) {
				handler.player.sendSystemMessage(Component.literal("Use /qa for the checklist or /qa return to reach the fixture."));
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
				dispatcher.register(literal("qa")
						.executes(context -> {
							showChecklist(qaPlayer(context.getSource(), dedicated));
							return 1;
						})
						.then(literal("return").executes(context -> {
							var player = qaPlayer(context.getSource(), dedicated);
							var level = player.level().getServer().overworld();
							var origin = scene.origin(level.getSeed());
							return run(level.getServer().createCommandSourceStack().withEntity(player).withLevel(level)
									.withPosition(Vec3.atLowerCornerOf(origin)), "tp @s ~0.5 ~ ~0.5 0 0");
						}))
						.then(literal("flyby").executes(context -> {
							if (scene != ManualQaScene.FLYBY) throw INACTIVE.create();
							var player = qaPlayer(context.getSource(), dedicated);
							flybyDelay = 0;
							return flyby(player);
						}))
						.then(literal("levels").executes(context -> {
							if (scene != ManualQaScene.SHARED) throw INACTIVE.create();
							var player = qaPlayer(context.getSource(), dedicated);
							return run(context.getSource().getServer().createCommandSourceStack().withEntity(player),
									"experience set @s 20 levels");
						}))));
	}

	private int flyby(ServerPlayer player) {
		var server = player.level().getServer();
		var level = server.overworld();
		var origin = scene.origin(level.getSeed());
		var source = server.createCommandSourceStack().withEntity(player).withLevel(level)
				.withPosition(Vec3.atLowerCornerOf(origin));
		run(source, "tp @s ~0.5 ~ ~0.5 0 -24");
		var start = origin.offset(-20, 18, 21);
		level.getChunkAt(start);
		if (AdventWorld.startFlyby(level, start)) return 1;
		player.sendSystemMessage(Component.literal("Santa couldn’t spawn. Clear the flight path and run /qa flyby."));
		return 0;
	}

	private ServerPlayer qaPlayer(CommandSourceStack source, boolean dedicated) throws CommandSyntaxException {
		if (!active(source.getServer(), dedicated)) throw INACTIVE.create();
		return source.getPlayerOrException();
	}

	private boolean active(MinecraftServer server, boolean dedicated) {
		return dedicated ? !server.isSingleplayer() : server.isSingleplayer() && scene.worldName().equals(server.getWorldData().getLevelName());
	}

	private static int run(CommandSourceStack source, String command) {
		int[] result = new int[1];
		source.getServer().getCommands().performPrefixedCommand(
				source.withSuppressedOutput().withCallback((success, value) -> result[0] = success ? value : 0), command);
		return result[0];
	}

	private void showChecklist(ServerPlayer player) {
		player.sendSystemMessage(Component.literal(scene.worldName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		for (int i = 0; i < scene.steps.length; i++) {
			player.sendSystemMessage(Component.literal((i + 1) + ". " + scene.steps[i]));
		}
		switch (scene) {
			case COMBAT -> {
				shortcut(player, "Summon Krampus", "/summon xmasjolly26:krampus ^ ^ ^10");
				shortcut(player, "Summon Krampus Rex", "/summon xmasjolly26:krampus_rex ^ ^ ^10");
				shortcut(player, "Damage the bell-test reindeer", "/damage @e[type=xmasjolly26:reindeer,tag=qa_bell_ally,limit=1] 8");
			}
			case REINDEER -> {
				shortcut(player, "Set midnight", "/time set midnight");
				shortcut(player, "Apply Darkness", "/effect give @s minecraft:darkness 30");
				shortcut(player, "Read red-nosed reindeer speed",
						"/attribute @e[type=xmasjolly26:reindeer,tag=qa_red,limit=1] minecraft:movement_speed base get");
				shortcut(player, "Read red-nosed reindeer jump strength",
						"/attribute @e[type=xmasjolly26:reindeer,tag=qa_red,limit=1] minecraft:jump_strength base get");
			}
			case FLYBY -> shortcut(player, "Replay Santa’s flight", "/qa flyby");
			case ARRIVAL -> {
				shortcut(player, "Midnight", "/time set midnight");
				shortcut(player, "Day " + AdventSchedule.LAST_DAY, "/christmas day " + AdventSchedule.LAST_DAY);
			}
			case ROLLOVER -> {
				for (String day : new String[]{"3", "4", "7", "8", "auto"}) {
					shortcut(player, "Day " + day, "/christmas day " + day);
				}
			}
			default -> { }
		}
	}

	private static void shortcut(ServerPlayer player, String label, String command) {
		player.sendSystemMessage(Component.literal("[" + label + "]").withStyle(style ->
				style.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.SuggestCommand(command))));
	}
}
