package net.christmasmc.christmas.mixin;

import java.util.Optional;
import java.util.stream.Stream;

import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.ToymakerMenu;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeMap.class)
abstract class AdventRecipesMixin {
	@Inject(method = "getRecipesFor", at = @At("RETURN"), cancellable = true)
	private <I extends RecipeInput, T extends Recipe<I>> void christmas$filter(
			RecipeType<T> type, I input, Level level, CallbackInfoReturnable<Stream<RecipeHolder<T>>> result) {
		result.setReturnValue(result.getReturnValue().filter(recipe -> AdventSchedule.recipeUnlocked(level, recipe)
				&& ToymakerMenu.allowsRecipe(recipe.id().identifier())));
	}
}

@Mixin(RecipeManager.class)
abstract class AdventCachedRecipeMixin {
	@Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
			at = @At("HEAD"), cancellable = true)
	private <I extends RecipeInput, T extends Recipe<I>> void christmas$filterCached(
			RecipeType<T> type, I input, Level level, RecipeHolder<T> cached, CallbackInfoReturnable<Optional<RecipeHolder<T>>> result) {
		if (cached != null && (!AdventSchedule.recipeUnlocked(level, cached) || !ToymakerMenu.allowsRecipe(cached.id().identifier()))) {
			result.setReturnValue(((RecipeManager) (Object) this).getRecipeFor(type, input, level));
		}
	}
}
