package net.christmasmc.christmas.advent;

import java.util.List;

import com.mojang.serialization.Codec;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.block.FairyLightsBlock;
import net.christmasmc.christmas.block.PresentBlock;
import net.christmasmc.christmas.block.PresentBlockEntity;
import net.christmasmc.christmas.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class AdventStorage {
	public static final DataComponentType<String> RECIPIENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			ChristmasMod.id("recipient"), DataComponentType.<String>builder()
					.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	public static final DataComponentType<java.util.UUID> HARNESS_TARGET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			ChristmasMod.id("harness_target"), DataComponentType.<java.util.UUID>builder()
					.persistent(net.minecraft.core.UUIDUtil.CODEC).networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC).build());

	private AdventStorage() {}
	public static void initialize() {}

	public static boolean isGift(ItemStack stack) {
		return stack.is(net.christmasmc.christmas.registry.ModBlocks.RED_PRESENT.asItem())
				|| stack.is(net.christmasmc.christmas.registry.ModBlocks.BLUE_PRESENT.asItem())
				|| stack.is(net.christmasmc.christmas.registry.ModBlocks.GREEN_PRESENT.asItem())
				|| stack.is(AdventContent.GOLDEN_PRESENT.asItem());
	}

	public static boolean validRecipient(String name) {
		return name.matches("[a-zA-Z0-9_]{1,16}");
	}

	public static ItemStack wrapped(ItemStack contents) {
		ItemStack present = new ItemStack(AdventContent.GOLDEN_PRESENT);
		present.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents.copy())));
		return present;
	}

	public static void fillRarePresent(PresentBlockEntity present, ServerLevel level) {
		present.setItem(0, new ItemStack(AdventContent.WORKSHOP_COIN, 4 + level.getRandom().nextInt(5)));
		present.setItem(1, new ItemStack(AdventSchedule.unlocked(level, 12) ? AdventContent.STARDUST : Items.DIAMOND));
	}

	public static class StockingBlock extends FairyLightsBlock implements EntityBlock {
		public StockingBlock(Properties p) { super(p); }
		@Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PresentBlockEntity(pos, state); }

		@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			return ticker(level, type);
		}

		@Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof PresentBlockEntity storage
					&& AdventSchedule.unlocked(level, 5)) {
				if (!storage.isEmpty()) AdventSchedule.progress(serverPlayer, "signed_sealed_delivered", "stocking");
				player.openMenu(storage);
			}
			return InteractionResult.SUCCESS;
		}
	}

	public static class WrapperBlock extends PresentBlock {
		public WrapperBlock(Properties p) { super(p); }
		@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			return ticker(level, type);
		}
	}

	private static <T extends BlockEntity> BlockEntityTicker<T> ticker(Level level, BlockEntityType<T> type) {
		if (level.isClientSide() || type != ModBlockEntities.PRESENT) return null;
		return (world, pos, state, entity) -> {
			if (world.getGameTime() % 20 == 0 && world instanceof ServerLevel server && entity instanceof PresentBlockEntity storage) {
				storage.tickAdventStorage(server);
			}
		};
	}
}
