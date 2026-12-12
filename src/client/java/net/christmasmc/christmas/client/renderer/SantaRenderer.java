package net.christmasmc.christmas.client.renderer;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventEntities.Santa;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.SantaModel;
import net.christmasmc.christmas.client.state.SantaRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class SantaRenderer extends MobRenderer<Santa, SantaRenderState, SantaModel> {
	private static final Identifier TEXTURE = ChristmasMod.id("textures/entity/santa.png");

	public SantaRenderer(EntityRendererProvider.Context context) {
		super(context, new SantaModel(context.bakeLayer(ModModelLayers.SANTA)), .58f);
	}

	@Override public SantaRenderState createRenderState() { return new SantaRenderState(); }
	@Override public Identifier getTextureLocation(SantaRenderState state) { return TEXTURE; }

	@Override public void extractRenderState(Santa santa, SantaRenderState state, float partialTick) {
		super.extractRenderState(santa, state, partialTick);
		state.riding = santa.isPassenger();
		float t = Santa.LAUGH_TICKS - santa.laughTicks() + partialTick;
		// Three chin lifts, with a longer final syllable.
		float beat = t < 10 ? t / 10 : t < 20 ? (t - 10) / 10 : (t - 20) / 15;
		state.laugh = t >= Santa.LAUGH_TICKS ? 0 : Mth.sin(beat * Mth.PI);
	}
}
