package net.christmasmc.christmas.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.registry.ModBlocks;
import net.christmasmc.christmas.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ChristmasTreeBlock extends BaseEntityBlock {
	public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 2);
	// Values 1–4 still identify legacy colors for saved trees and their loot table.
	static final int STORED_COLOR = 5;
	static final Map<Direction, IntegerProperty> HOOKS = Map.of(
			Direction.NORTH, IntegerProperty.create("north", 0, STORED_COLOR),
			Direction.EAST, IntegerProperty.create("east", 0, STORED_COLOR),
			Direction.SOUTH, IntegerProperty.create("south", 0, STORED_COLOR),
			Direction.WEST, IntegerProperty.create("west", 0, STORED_COLOR));
	private static final VoxelShape[] SHAPES = {
			box(0, 0, 0, 16, 16, 16), box(1, 0, 1, 15, 16, 15), box(3, 0, 3, 13, 16, 13)
	};

	public static Block ornament(int color) {
		return ModBlocks.ORNAMENTS.get(color - 1);
	}

	@Override
	public ChristmasTreeBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ChristmasTreeBlockEntity(pos, state);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		var drops = new ArrayList<>(super.getDrops(state, params));
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ChristmasTreeBlockEntity tree)
			tree.addDrops(drops);
		return drops;
	}

	public ChristmasTreeBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(TIER);
		HOOKS.values().forEach(builder::add);
	}

	/** Every face of every tier carries four ornaments: 48 in all. */
	private boolean fullyTrimmed(Level level, BlockPos base) {
		for (int i = 0; i <= 2; i++) {
			if (!(level.getBlockEntity(base.above(i)) instanceof ChristmasTreeBlockEntity tier)) return false;
			for (var side : Direction.Plane.HORIZONTAL) if (tier.count(side) < 4) return false;
		}
		return true;
	}

	public static boolean decorated(BlockState state) {
		for (var hook : HOOKS.values()) if (state.getValue(hook) != 0) return true;
		return false;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(TIER)];
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		var level = context.getLevel();
		var pos = context.getClickedPos();
		if (level.isOutsideBuildHeight(pos.above(2)) || !canSupportCenter(level, pos.below(), Direction.UP)) return null;
		for (int i = 1; i <= 2; i++) {
			var above = pos.above(i);
			var tier = defaultBlockState().setValue(TIER, i);
			if (!level.getBlockState(above).canBeReplaced(context)
					|| !level.isUnobstructed(tier, above, CollisionContext.empty())) return null;
		}
		return defaultBlockState();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		for (int i = 1; i <= 2; i++) level.setBlockAndUpdate(pos.above(i), defaultBlockState().setValue(TIER, i));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbor, BlockState other, RandomSource random) {
		if (!side.getAxis().isVertical()) return state;
		int expected = state.getValue(TIER) + side.getStepY();
		if (expected > 2) return state;
		boolean supported = expected < 0 ? canSupportCenter(level, neighbor, Direction.UP)
				: other.is(this) && other.getValue(TIER) == expected;
		return supported ? state : Blocks.AIR.defaultBlockState();
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.hasInfiniteMaterials()) {
			// Remove companion tiers without triggering survival loot via neighbor updates.
			var base = pos.below(state.getValue(TIER));
			for (int i = 0; i <= 2; i++) {
				var part = base.above(i);
				var other = level.getBlockState(part);
				if (!part.equals(pos) && other.is(this) && other.getValue(TIER) == i)
					level.setBlock(part, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_KNOWN_SHAPE);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit) {
		var side = hit.getDirection();
		var hook = HOOKS.get(side);
		if (hook == null || !player.mayBuild()) return InteractionResult.PASS;
		int next = 0;
		if (!stack.isEmpty()) {
			for (int i = 0; i < ModBlocks.ORNAMENTS.size(); i++) if (stack.is(ModBlocks.ORNAMENTS.get(i).asItem())) next = i + 1;
			if (next == 0) return InteractionResult.PASS;
		}
		if (!(level.getBlockEntity(pos) instanceof ChristmasTreeBlockEntity tree)) return InteractionResult.PASS;
		int count = tree.count(side);
		if (next == 0 && count == 0) return InteractionResult.PASS;
		if (next != 0 && count == 4) return InteractionResult.SUCCESS;
		if (player instanceof ServerPlayer server) {
			int slot = next == 0 ? count - 1 : count;
			int old = tree.color(side, slot);
			if (slot == 0) {
				if (!level.setBlockAndUpdate(pos, state.setValue(hook, Math.min(next, STORED_COLOR)))) return InteractionResult.FAIL;
				if (next >= STORED_COLOR || old >= STORED_COLOR) tree.setExtra(side, 0, next);
			} else {
				tree.setExtra(side, slot, next);
			}
			if (next != 0) {
				AdventSchedule.progress(server, "deck_the_halls", BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
				stack.consume(1, player);
				if (fullyTrimmed(level, pos.below(state.getValue(TIER)))) AdventSchedule.progress(server, "fully_trimmed", "trim");
			} else if (!player.hasInfiniteMaterials()) {
				player.getInventory().placeItemBackInInventory(new ItemStack(ornament(old)), Prediction.SERVER_ONLY);
			}
			level.playSound(null, pos, ModSounds.JINGLE, SoundSource.BLOCKS, .45f, .9f + .15f * state.getValue(TIER));
			var point = hit.getLocation();
			server.level().sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 6, .1, .12, .1, .015);
		}
		return InteractionResult.SUCCESS;
	}
}
