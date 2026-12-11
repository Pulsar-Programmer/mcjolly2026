package net.christmasmc.christmas.block;

import net.minecraft.world.level.block.LadderBlock;

/**
 * A thin strand of coloured lights that attaches flat against a wall, the way a ladder does.
 * It is not in the climbable tag, so players can't climb it.
 */
public class FairyLightsBlock extends LadderBlock {
	public FairyLightsBlock(Properties properties) {
		super(properties);
	}
}
