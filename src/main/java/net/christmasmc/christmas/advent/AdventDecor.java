package net.christmasmc.christmas.advent;

import net.christmasmc.christmas.block.OrnamentBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class AdventDecor {
	public static final IntegerProperty ICING = IntegerProperty.create("frosted", 0, 2);

	private AdventDecor() {}

	public static class FrostedBlock extends Block {
		public FrostedBlock(Properties p) { super(p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class FrostedStairs extends StairBlock {
		public FrostedStairs(BlockState base, Properties p) { super(base, p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class FrostedSlab extends SlabBlock {
		public FrostedSlab(Properties p) { super(p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class FrostedDoor extends DoorBlock {
		public FrostedDoor(Properties p) { super(BlockSetType.DEFAULT_WOOD, p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class FrostedTrapdoor extends TrapDoorBlock {
		public FrostedTrapdoor(Properties p) { super(BlockSetType.DEFAULT_WOOD, p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class FrostedFence extends FenceBlock {
		public FrostedFence(Properties p) { super(p); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ICING);
		}
	}

	public static class WorkbenchBlock extends CraftingTableBlock {
		public WorkbenchBlock(Properties p) { super(p); }
		@Override protected net.minecraft.world.MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
			return new net.minecraft.world.SimpleMenuProvider((id, inventory, player) ->
					new ToymakerMenu(id, inventory, net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos)),
					net.minecraft.network.chat.Component.translatable("block.xmasjolly26.toymakers_workbench"));
		}
	}

	public static class GumdropBlock extends SlimeBlock {
		public GumdropBlock(Properties p) { super(p); }
		@Override public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
			entity.causeFallDamage(distance, 0, level.damageSources().fall());
			if (level instanceof net.minecraft.server.level.ServerLevel && entity instanceof net.minecraft.server.level.ServerPlayer player
					&& distance >= 2 && !entity.isSuppressingBounce()) {
				AdventSchedule.progress(player, "sugarcoated_fortress", "bounce");
			}
		}
	}

	public static class ChimneyBlock extends Block {
		public ChimneyBlock(Properties p) { super(p); }

		@Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + .5, pos.getY() + 1.1 + random.nextDouble(),
					pos.getZ() + .5, 0, .06, 0);
		}
	}

	public static class SnowglobeBlock extends Block {
		public SnowglobeBlock(Properties p) { super(p); }

		@Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			BlockPos.MutableBlockPos column = new BlockPos.MutableBlockPos();
			for (int i = 0; i < 10; i++) {
				double distance = Math.sqrt(random.nextDouble()) * 6;
				double angle = random.nextDouble() * Math.TAU;
				double x = pos.getX() + .5 + Math.cos(angle) * distance;
				double z = pos.getZ() + .5 + Math.sin(angle) * distance;

				// Keep each flake below the first ceiling in its own column.
				int height = 1;
				while (height < 8 && level.isEmptyBlock(column.set(x, pos.getY() + height, z))) {
					height++;
				}
				if (height == 1) continue;
				double y = pos.getY() + 1.1 + random.nextDouble() * (height - 1.2);
				level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z,
						random.triangle(0, .025), -.02 - random.nextDouble() * .04, random.triangle(0, .025));
			}
		}
	}

	public static class TopperBlock extends OrnamentBlock {
		public TopperBlock(Properties p) { super(p); }
		@Override public BlockState getStateForPlacement(BlockPlaceContext context) {
			return context.getLevel().getBlockState(context.getClickedPos().below()).is(Blocks.SPRUCE_LEAVES)
					&& context.getLevel().getFluidState(context.getClickedPos()).isEmpty()
					? defaultBlockState().setValue(HANGING, false) : null;
		}
		@Override protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
			return level.getBlockState(pos.below()).is(Blocks.SPRUCE_LEAVES);
		}

		@Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + random.nextDouble() * 3,
					pos.getZ() + 0.5, 0, 0.05, 0);
		}
	}
	public static class TreatPlateBlock extends Block {
		public TreatPlateBlock(Properties p) { super(p); }

		@Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
				BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
			return Block.box(2, 0, 2, 14, 3, 14);
		}

		@Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer,
				net.minecraft.world.item.ItemStack stack) {
			if (placer instanceof net.minecraft.server.level.ServerPlayer player) AdventWorld.prepareSanta(player, pos);
		}
	}

}
