package net.christmasmc.christmas.block;

import java.util.Arrays;
import java.util.List;

import net.christmasmc.christmas.registry.ModBlockEntities;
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
	// The first ornament stays in the original block state for saved trees, lighting and loot.
	// Only the three extra colors per face need storage. No ticking or extra block states.
	private final int[] extras = new int[12];

	public ChristmasTreeBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CHRISTMAS_TREE, pos, state);
	}

	public int color(Direction side, int slot) {
		return slot == 0 ? getBlockState().getValue(ChristmasTreeBlock.HOOKS.get(side))
				: extras[side.get2DDataValue() * 3 + slot - 1];
	}

	public int count(Direction side) {
		int n = 0;
		while (n < 4 && color(side, n) != 0) n++;
		return n;
	}

	void setExtra(Direction side, int slot, int color) {
		extras[side.get2DDataValue() * 3 + slot - 1] = color;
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
				if (saved[i] >= 1 && saved[i] <= 4) extras[i] = saved[i];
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
