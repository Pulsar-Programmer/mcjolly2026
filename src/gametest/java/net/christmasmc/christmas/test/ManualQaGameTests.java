package net.christmasmc.christmas.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.christmasmc.christmas.advent.AdventContent;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.ParseContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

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

	@GameTest(maxTicks = 90)
	public void automationFixtureRoutesAGiftFromChestToChest(GameTestHelper helper) {
		var level = helper.getLevel();
		var player = helper.makeMockServerPlayerInLevel();
		var origin = helper.absolutePos(new BlockPos(0, 110, 0));
		ManualQaScene.AUTOMATION.install(level, player, origin, false);
		var wrapper = origin.offset(0, 0, 8);
		var lever = wrapper.east();
		var input = (ChestBlockEntity) level.getBlockEntity(wrapper.above(2));
		var output = (ChestBlockEntity) level.getBlockEntity(wrapper.below(2));
		input.setItem(0, new ItemStack(Items.COOKIE, 2));
		input.setItem(1, new ItemStack(AdventContent.GOLD_WRAPPING_PAPER));
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(input.isEmpty(), "Both supplies should reach the unpowered wrapper");
			helper.assertTrue(output.isEmpty(), "Unpowered wrapper should leave the output empty");
			var state = level.getBlockState(lever);
			level.setBlockAndUpdate(lever, state.setValue(LeverBlock.POWERED, true));
			helper.assertTrue(level.hasNeighborSignal(wrapper), "The fixture lever should power the wrapper");
		});
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(output.getItem(0).is(AdventContent.GOLDEN_PRESENT.asItem()),
					"The output hopper should carry the finished present into the lower chest");
			player.discard();
			helper.succeed();
		});
	}

}
