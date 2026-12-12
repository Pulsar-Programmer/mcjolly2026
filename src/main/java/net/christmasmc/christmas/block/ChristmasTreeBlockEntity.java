package net.christmasmc.christmas.block;

import java.util.Arrays;
import java.util.List;

import net.christmasmc.christmas.registry.ModBlockEntities;
import net.christmasmc.christmas.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ChristmasTreeBlockEntity extends BlockEntity {
	// Preserve the original 12 extra slots. The last four store first-slot colors
	// beyond the legacy palette without multiplying the block state count by 18^4.
	private final int[] extras = new int[16];

	public ChristmasTreeBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CHRISTMAS_TREE, pos, state);
	}

	public int color(Direction side, int slot) {
		if (slot == 0) {
			int hook = getBlockState().getValue(ChristmasTreeBlock.HOOKS.get(side));
			if (hook != ChristmasTreeBlock.STORED_COLOR) return hook;
		}
		return extras[index(side, slot)];
	}

	private static int index(Direction side, int slot) {
		int face = side.get2DDataValue();
		return slot == 0 ? 12 + face : face * 3 + slot - 1;
	}

	public int count(Direction side) {
		int n = 0;
		while (n < 4 && color(side, n) != 0) n++;
		return n;
	}

	void setExtra(Direction side, int slot, int color) {
		extras[index(side, slot)] = color;
		setChanged();
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	void addDrops(List<ItemStack> drops) {
		for (int color : extras) if (color != 0) drops.add(new ItemStack(ChristmasTreeBlock.ornament(color)));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putIntArray("extra_ornaments", extras.clone());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Arrays.fill(extras, 0);
		input.getIntArray("extra_ornaments").ifPresent(saved -> {
			for (int i = 0; i < Math.min(saved.length, extras.length); i++) {
				if (saved[i] >= 1 && saved[i] <= ModBlocks.ORNAMENTS.size()) extras[i] = saved[i];
			}
		});
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
