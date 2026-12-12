package net.christmasmc.christmas.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.ParseContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ManualQaGameTests {
	@GameTest
	public void manualQaFixturesInstallInTheLoadedGame(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var parser = server.getCommands().parseBox();
		var context = ParseContext.of(server.createCommandSourceStack().withLevel(helper.getLevel()));
		for (String command : ManualQaScene.WORLD_SETTINGS.lines().toList()) {
			try {
				parser.parse(command, context).unpack();
			} catch (CommandSyntaxException exception) {
				throw new IllegalArgumentException("Invalid QA world setting: " + command, exception);
			}
		}
		var player = helper.makeMockServerPlayerInLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(0, 110, 0));
		for (ManualQaScene scene : ManualQaScene.values()) {
			player.getInventory().clearContent();
			scene.install(helper.getLevel(), player, origin.above(scene.ordinal() * 12), false);
		}
		player.discard();
		helper.succeed();
	}
}
