package net.christmasmc.christmas.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.ReindeerModel;
import net.christmasmc.christmas.client.state.ReindeerRenderState;
import net.christmasmc.christmas.entity.ReindeerEntity;
import net.christmasmc.christmas.registry.ModItems;

public class ReindeerRenderer extends MobRenderer<ReindeerEntity, ReindeerRenderState, ReindeerModel> {
	private static final Identifier NORMAL = ChristmasMod.id("textures/entity/reindeer_plain.png");
	private static final Identifier TEXTURE = ChristmasMod.id("textures/entity/reindeer.png");
	private static final Identifier PLAIN_BELL = ChristmasMod.id("textures/entity/reindeer_plain_bell.png");
	private static final Identifier PLAIN_HARNESS = ChristmasMod.id("textures/entity/reindeer_plain_harness.png");
	private static final Identifier BELL = ChristmasMod.id("textures/entity/reindeer_bell.png");
	private static final Identifier HARNESS = ChristmasMod.id("textures/entity/reindeer_harness.png");

	public ReindeerRenderer(EntityRendererProvider.Context context) {
		super(context, new ReindeerModel(context.bakeLayer(ModModelLayers.REINDEER)), 0.7f);
	}

	@Override
	public ReindeerRenderState createRenderState() {
		return new ReindeerRenderState();
	}

	@Override
	public void extractRenderState(ReindeerEntity entity, ReindeerRenderState state, float tickProgress) {
		super.extractRenderState(entity, state, tickProgress);
		state.calf = entity.isBaby();
		state.redNosed = entity.isRedNosed();
		state.tamed = entity.isTamed();
		var accessory = entity.getItemBySlot(EquipmentSlot.BODY);
		state.bell = accessory.is(ModItems.SLEIGH_BELL);
		state.harness = accessory.is(ModItems.FESTIVE_HARNESS);
	}

	@Override
	public Identifier getTextureLocation(ReindeerRenderState state) {
		if (state.bell) return state.redNosed ? BELL : PLAIN_BELL;
		if (state.harness) return state.redNosed ? HARNESS : PLAIN_HARNESS;
		return state.redNosed ? TEXTURE : NORMAL;
	}
}
