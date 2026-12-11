package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.ToymakerMenu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerMenu.class)
abstract class AdventCraftingMixin {
	@Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
	private void christmas$checkResult(int slot, int button, ContainerInput input, Player player, CallbackInfo callback) {
		if (!(player.level() instanceof ServerLevel level) || !((Object) this instanceof AbstractCraftingMenu menu)
				|| slot != menu.getResultSlot().index || !(menu.getResultSlot().container instanceof ResultContainer result)) return;
		var recipe = result.getRecipeUsed();
		if (recipe == null) return;
		if (!AdventSchedule.recipeUnlocked(level, recipe) || ToymakerMenu.requiresBench(recipe.id().identifier())
				&& (!(menu instanceof ToymakerMenu bench) || !bench.hasCatalyst())) {
			menu.slotsChanged(menu.getInputGridSlots().getFirst().container);
			callback.cancel();
		}
	}
}

@Mixin(AbstractCraftingMenu.class)
abstract class AdventRecipePlacementMixin {
	@Inject(method = "handlePlacement", at = @At("HEAD"), cancellable = true)
	private void christmas$checkPlacement(boolean all, boolean creative, RecipeHolder<?> recipe, ServerLevel level,
			Inventory inventory, CallbackInfoReturnable<RecipeBookMenu.PostPlaceAction> result) {
		if (!AdventSchedule.recipeUnlocked(level, recipe)
				|| ToymakerMenu.requiresBench(recipe.id().identifier()) && !((Object) this instanceof ToymakerMenu)) {
			result.setReturnValue(RecipeBookMenu.PostPlaceAction.NOTHING);
		}
	}
}
