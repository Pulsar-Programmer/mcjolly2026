package net.christmasmc.christmas.item;

import net.christmasmc.christmas.FrostEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A warm drink: on top of its Regeneration effect, it fully thaws anyone who is freezing. */
public class HotCocoaItem extends Item {
	public HotCocoaItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (!level.isClientSide()) {
			FrostEffects.thaw(entity);
		}

		return super.finishUsingItem(stack, level, entity);
	}
}
