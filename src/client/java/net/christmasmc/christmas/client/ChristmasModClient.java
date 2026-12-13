package net.christmasmc.christmas.client;

import net.minecraft.client.Minecraft;
import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventEntities;
import net.christmasmc.christmas.advent.AdventSchedule;
import net.christmasmc.christmas.advent.AdventStorage;
import net.christmasmc.christmas.advent.ToymakerMenu;
import net.christmasmc.christmas.advent.WishMenu;
import net.christmasmc.christmas.advent.GiftWrapperMenu;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;
import net.christmasmc.christmas.client.renderer.ChristmasTreeRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.christmasmc.christmas.client.renderer.ElfRenderer;
import net.christmasmc.christmas.client.renderer.SantaRenderer;
import net.christmasmc.christmas.client.renderer.GrappleRenderer;
import net.christmasmc.christmas.client.renderer.FestiveHeadwear;
import net.christmasmc.christmas.client.renderer.KrampusRenderer;
import net.christmasmc.christmas.client.renderer.ReindeerRenderer;
import net.christmasmc.christmas.client.renderer.SleighRenderer;
import net.christmasmc.christmas.entity.SleighEntity;
import net.christmasmc.christmas.registry.ModEntities;

public class ChristmasModClient implements ClientModInitializer {
	private SleighEntity drivenSleigh;
	private int adventDay = -1;

	@Override
	public void onInitializeClient() {
		ModModelLayers.register();
		BlockEntityRendererProvider<ChristmasTreeBlockEntity, ChristmasTreeRenderer.State> tree = ChristmasTreeRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ChristmasMod.id("christmas_tree"), tree);
		FestiveHeadwear.register();
		GrappleRenderer.register();

		registerRenderer(ModEntities.ELF, ElfRenderer::new);
		registerRenderer(ModEntities.REINDEER, ReindeerRenderer::new);
		registerRenderer(ModEntities.KRAMPUS, KrampusRenderer::new);
		registerRenderer(ModEntities.SLEIGH, SleighRenderer::new);
		registerRenderer(AdventEntities.SANTA, SantaRenderer::new);
		registerRenderer(AdventEntities.NUTCRACKER, context -> new ElfRenderer(context, "nutcracker_sentinel", .95f, ModModelLayers.NUTCRACKER));
		registerRenderer(AdventEntities.GINGERBREAD_GOLEM, context -> new ElfRenderer(context, "gingerbread_golem", .62f));
		registerRenderer(AdventEntities.REX, context -> new KrampusRenderer(context, "krampus_rex"));
		MenuScreens.ScreenConstructor<net.minecraft.world.inventory.CraftingMenu, ToymakerScreen> toymaker = (menu, inventory, title) -> new ToymakerScreen((ToymakerMenu) menu, inventory, title);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ChristmasMod.id("toymakers_workbench"), toymaker);
		MenuScreens.ScreenConstructor<WishMenu, WishScreen> wishes = WishScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ChristmasMod.id("wish_list"), wishes);

		MenuScreens.ScreenConstructor<GiftWrapperMenu, GiftWrapperScreen> wrapper = GiftWrapperScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ChristmasMod.id("gift_wrapper"), wrapper);

		ClientPlayNetworking.registerGlobalReceiver(AdventSchedule.DayPayload.TYPE, (payload, context) -> {
			int previous = adventDay;
			adventDay = payload.day();
			if (previous >= 0 && adventDay > previous) {
				SystemToast.add(context.client().gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
						Component.literal("December " + (adventDay + AdventSchedule.START_DAY - 1)), Component.literal(AdventSchedule.title(adventDay)));
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> adventDay = -1);
		ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> {
			var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (ToymakerMenu.requiresBench(item))
				lines.add(Component.translatable("item.xmasjolly26.workbench_recipe").withStyle(net.minecraft.ChatFormatting.GRAY));
			if (stack.has(AdventStorage.RECIPIENT))
				lines.add(Component.translatable("item.xmasjolly26.present.recipient", stack.get(AdventStorage.RECIPIENT)));
		});
		ClientTickEvents.START_CLIENT_TICK.register(this::driveSleigh);

		// Both entities must have captured their previous pose before we move the team.
		// Otherwise a deer ticking after its sleigh renders at the new position for every frame.
		var sleighs = new java.util.HashSet<SleighEntity>();
		ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof SleighEntity sleigh) sleighs.add(sleigh);
		});
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> sleighs.remove(entity));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> sleighs.clear());
		ClientTickEvents.END_LEVEL_TICK.register(level -> {
			for (SleighEntity sleigh : sleighs) {
				if (sleigh.level() == level && !sleigh.isRemoved()) sleigh.positionClientTeam();
			}
		});
	}

	private void driveSleigh(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || !(player.getControlledVehicle() instanceof SleighEntity sleigh)) {
			this.drivenSleigh = null;
			return;
		}
		sleigh.setDriverInput(player.input.keyPresses);
		if (this.drivenSleigh != sleigh) {
			player.sendOverlayMessage(Component.translatable("entity.xmasjolly26.sleigh.controls",
					client.options.keyUp.getTranslatedKeyMessage(), client.options.keyLeft.getTranslatedKeyMessage(),
					client.options.keyRight.getTranslatedKeyMessage(), client.options.keyDown.getTranslatedKeyMessage(),
					client.options.keyJump.getTranslatedKeyMessage(), client.options.keyShift.getTranslatedKeyMessage()));
			this.drivenSleigh = sleigh;
		}
	}

	private static <T extends Entity> void registerRenderer(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, EntityType.getKey(type), renderer);
	}
}
