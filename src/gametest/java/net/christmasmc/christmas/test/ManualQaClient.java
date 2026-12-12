package net.christmasmc.christmas.test;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ManualQaClient implements ClientModInitializer {
	private static final long SEED = 2026L;
	private boolean openedWorld;
	private boolean installedFixture;
	private FileLock clientLock;

	@Override
	public void onInitializeClient() {
		String number = System.getProperty("christmas.qa.scene");
		if (number == null) return;

		ManualQaScene scene = ManualQaScene.fromNumber(number);
		String name = "Christmas QA " + number + " - " + scene.title;
		lockClient(FabricLoader.getInstance().getGameDir());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Screen screen = client.screen;
			if (openedWorld || client.getOverlay() != null
					|| (!(screen instanceof TitleScreen) && !(screen instanceof AccessibilityOnboardingScreen))) return;
			openedWorld = true;
			LevelSettings settings = new LevelSettings(
					name, GameType.SURVIVAL, false, Difficulty.NORMAL, true,
					new net.minecraft.world.level.gamerules.GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
			client.createWorldOpenFlows().createFreshLevel(
					"qa-" + number + "-" + UUID.randomUUID(), settings, new WorldOptions(SEED, false, false),
					registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
							.getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
					screen);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (installedFixture || !server.isSingleplayer() || !name.equals(server.getWorldData().getLevelName())
					|| server.getPlayerList().getPlayers().isEmpty()) return;
			installedFixture = true;
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = server.overworld();
			BlockPos origin = scene.origin(level.getSeed());
			scene.install(level, player, origin, true);
			player.sendSystemMessage(Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
			for (int i = 0; i < scene.steps.length; i++) {
				player.sendSystemMessage(Component.literal((i + 1) + ". " + scene.steps[i]));
			}
			if (scene == ManualQaScene.COMBAT) {
				shortcut(player, "Summon Krampus", "/summon christmas:krampus ^ ^ ^10");
				shortcut(player, "Summon Krampus Rex", "/summon christmas:krampus_rex ^ ^ ^10");
				shortcut(player, "Damage the bell-test reindeer",
						"/damage @e[type=christmas:reindeer,tag=qa_bell_ally,limit=1] 8");
			}
			if (scene == ManualQaScene.REINDEER) {
				shortcut(player, "Set midnight", "/time set midnight");
				shortcut(player, "Apply Darkness", "/effect give @s minecraft:darkness 30");
				shortcut(player, "Read red-nosed reindeer speed",
						"/attribute @e[type=christmas:reindeer,tag=qa_red,limit=1] minecraft:movement_speed base get");
				shortcut(player, "Read red-nosed reindeer jump strength",
						"/attribute @e[type=christmas:reindeer,tag=qa_red,limit=1] minecraft:jump_strength base get");
			}
		});
	}

	private void lockClient(Path gameDirectory) {
		try {
			FileChannel channel = FileChannel.open(
					gameDirectory.resolve("qa-client.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
			clientLock = channel.tryLock();
			if (clientLock != null) return;
			channel.close();
		} catch (IOException error) {
			throw new IllegalStateException("Could not lock the Minecraft QA client directory.", error);
		}
		throw new IllegalStateException("Close the current Minecraft QA client before launching the next scene.");
	}

	private static void shortcut(ServerPlayer player, String label, String command) {
		player.sendSystemMessage(Component.literal("[" + label + "]").withStyle(style ->
				style.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.SuggestCommand(command))));
	}
}
