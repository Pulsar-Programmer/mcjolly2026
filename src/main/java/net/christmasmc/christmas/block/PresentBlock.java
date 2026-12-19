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
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.advent.AdventEvents;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventStorage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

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
			if (present.sealed()) {
				player.sendSystemMessage(AdventSchedule.opensOn(present.unlockDay()));
				return InteractionResult.FAIL;
			}
			if (!present.canOpen(player)) {
				if (player instanceof ServerPlayer thief) AdventEvents.reputation(thief, 4);
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80));
				serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + 1,
						pos.getZ() + .5, 15, .3, .2, .3, .02);
				return InteractionResult.FAIL;
			}
			present.prepareLoot(serverLevel);
			player.openMenu(present);
			if (!state.is(AdventContent.WRAPPER)) burstConfetti(serverLevel, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
		var drops = super.getDrops(state, params);
		// A broken Golden Present drops as a spent box, so placing it again never rolls its reward again.
		if (state.is(AdventContent.GOLDEN_PRESENT)) {
			for (var drop : drops) if (drop.is(asItem())) PresentBlockEntity.markSpent(drop);
		}
		return drops;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		if (!(placer instanceof ServerPlayer player) || !(level.getBlockEntity(pos) instanceof PresentBlockEntity present)
				|| state.is(AdventContent.WRAPPER)) return;
		String recipient = stack.get(AdventStorage.RECIPIENT);
		if (recipient == null) {
			var name = stack.get(DataComponents.CUSTOM_NAME);
			if (name == null) return;
			recipient = name.getString().trim();
		}
		if (!AdventStorage.validRecipient(recipient)) return;
		present.setRecipient(recipient);
		present.rememberPlacer(player);
		if (!recipient.equalsIgnoreCase(player.getGameProfile().name())) {
			AdventSchedule.progress(player, "signed_sealed_delivered", "wrap");
			AdventEvents.reputation(player, -2);
		}
	}

	@Override
	protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos,
			net.minecraft.world.level.Explosion explosion,
			java.util.function.BiConsumer<ItemStack, BlockPos> drops) {
		if (level.getBlockEntity(pos) instanceof PresentBlockEntity present && present.isLockedGift()) return;
		super.onExplosionHit(state, level, pos, explosion, drops);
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
