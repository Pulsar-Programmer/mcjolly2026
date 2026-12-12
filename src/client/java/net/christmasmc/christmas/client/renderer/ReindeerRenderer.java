package net.christmasmc.christmas.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.ReindeerModel;
import net.christmasmc.christmas.client.state.ReindeerRenderState;
import net.christmasmc.christmas.entity.ReindeerEntity;

public class ReindeerRenderer extends MobRenderer<ReindeerEntity, ReindeerRenderState, ReindeerModel> {
	private static final Identifier NORMAL = ChristmasMod.id("textures/entity/reindeer_plain.png");
	private static final Identifier TEXTURE = ChristmasMod.id("textures/entity/reindeer.png");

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
	}

	@Override
	public Identifier getTextureLocation(ReindeerRenderState state) {
		return state.redNosed ? TEXTURE : NORMAL;
	}
}
