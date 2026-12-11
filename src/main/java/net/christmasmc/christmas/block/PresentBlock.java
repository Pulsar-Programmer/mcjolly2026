package net.christmasmc.christmas.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import net.christmasmc.christmas.registry.ModSounds;

/**
 * A wrapped present. It stores 27 stacks like a chest, drops its contents when broken,
 * and bursts into confetti with a jingle every time someone opens it.
 */
public class PresentBlock extends BaseEntityBlock {
	private static final int[] CONFETTI_COLORS = {0xE53935, 0x43A047, 0x1E88E5, 0xFDD835, 0xFFFFFF, 0xD81B60};

	public PresentBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof PresentBlockEntity present) {
			player.openMenu(present);
			burstConfetti(serverLevel, pos);
		}

		return InteractionResult.SUCCESS;
	}

	public static void burstConfetti(ServerLevel level, BlockPos pos) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 1.1;
		double z = pos.getZ() + 0.5;

		for (int color : CONFETTI_COLORS) {
			level.sendParticles(new DustParticleOptions(color, 1.0f), x, y, z, 8, 0.35, 0.4, 0.35, 0.15);
		}

		level.playSound(null, pos, ModSounds.PRESENT_OPEN, SoundSource.BLOCKS, 0.8f, 0.9f + level.getRandom().nextFloat() * 0.2f);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PresentBlockEntity(pos, state);
	}
}
