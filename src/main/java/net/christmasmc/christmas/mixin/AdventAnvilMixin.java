package net.christmasmc.christmas.mixin;

import net.christmasmc.christmas.advent.AdventStorage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
abstract class AdventAnvilMixin {
	@Inject(method = "createResult", at = @At("RETURN"))
	private void christmas$assignRecipient(CallbackInfo callback) {
		AnvilMenu menu = (AnvilMenu) (Object) this;
		var result = menu.getSlot(2).getItem();
		if (!AdventStorage.isGift(result)) return;
		var customName = result.get(DataComponents.CUSTOM_NAME);
		String recipient = customName == null ? "" : customName.getString().trim();
		if (AdventStorage.validRecipient(recipient)) result.set(AdventStorage.RECIPIENT, recipient);
		else result.remove(AdventStorage.RECIPIENT);
		menu.broadcastChanges();
	}
}
