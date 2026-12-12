package net.christmasmc.christmas.test;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ManualQaClient implements ClientModInitializer {
	private static final long SEED = 2026L;
	private boolean openedWorld;
	private FileLock clientLock;

	@Override
	public void onInitializeClient() {
		String number = System.getProperty("christmas.qa.scene");
		if (number == null) return;

		ManualQaScene scene = ManualQaScene.fromNumber(number);
		String name = scene.worldName();
		lockClient(FabricLoader.getInstance().getGameDir());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Screen screen = client.gui.screen();
			if (openedWorld || client.gui.overlay() != null
					|| (!(screen instanceof TitleScreen) && !(screen instanceof AccessibilityOnboardingScreen))) return;
			openedWorld = true;
			LevelSettings settings = new LevelSettings(
					name, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false),
					true, WorldDataConfiguration.DEFAULT);
			client.createWorldOpenFlows().createFreshLevel(
					"qa-" + number + "-" + UUID.randomUUID(), settings, new WorldOptions(SEED, false, false),
					registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
							.getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
					screen);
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
}
