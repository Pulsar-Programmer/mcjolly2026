package net.christmasmc.christmas.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.KrampusModel;
import net.christmasmc.christmas.client.state.KrampusRenderState;
import net.christmasmc.christmas.entity.KrampusEntity;

public class KrampusRenderer extends MobRenderer<KrampusEntity, KrampusRenderState, KrampusModel> {
	private final Identifier texture;

	public KrampusRenderer(EntityRendererProvider.Context context) {
		this(context, "krampus");
	}

	public KrampusRenderer(EntityRendererProvider.Context context, String skin) {
		super(context, new KrampusModel(context.bakeLayer(ModModelLayers.KRAMPUS)), 0.8f);
		this.texture = ChristmasMod.id("textures/entity/" + skin + ".png");
	}

	@Override
	public KrampusRenderState createRenderState() {
		return new KrampusRenderState();
	}

	@Override
	public void extractRenderState(KrampusEntity entity, KrampusRenderState state, float tickProgress) {
		super.extractRenderState(entity, state, tickProgress);
		state.swing = entity.getSwingAnimation(tickProgress);
	}

	@Override
	public Identifier getTextureLocation(KrampusRenderState state) {
		return texture;
	}
}
