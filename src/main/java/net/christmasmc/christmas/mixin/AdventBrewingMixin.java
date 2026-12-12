package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventContent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PotionBrewing.class)
abstract class AdventBrewingMixin {
	@Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
	private void christmas$allowCursedCoal(ItemStack ingredient, CallbackInfoReturnable<Boolean> result) {
		if (ingredient.is(AdventContent.CURSED_COAL)) result.setReturnValue(true);
	}

	@Inject(method = "hasMix", at = @At("HEAD"), cancellable = true)
	private void christmas$hasFrostbiteMix(ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> result) {
		if (christmas$isFrostbiteMix(input, ingredient)) result.setReturnValue(true);
	}

	@Inject(method = "mix", at = @At("HEAD"), cancellable = true)
	private void christmas$brewFrostbite(ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> result) {
		if (christmas$isFrostbiteMix(input, ingredient)) result.setReturnValue(new ItemStack(AdventContent.FROSTBITE_POTION));
	}

	@Unique
	private static boolean christmas$isFrostbiteMix(ItemStack input, ItemStack ingredient) {
		return ingredient.is(AdventContent.CURSED_COAL) && input.is(Items.POTION)
				&& input.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.AWKWARD);
	}
}
