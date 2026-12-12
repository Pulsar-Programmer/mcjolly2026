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
	private static final Identifier REST = ChristmasMod.id("textures/entity/santa.png");
	private static final Identifier SMILE = ChristmasMod.id("textures/entity/santa_smile.png");
	private static final Identifier GRIN = ChristmasMod.id("textures/entity/santa_grin.png");

	public SantaRenderer(EntityRendererProvider.Context context) {
		super(context, new SantaModel(context.bakeLayer(ModModelLayers.SANTA)), .58f);
	}

	@Override public SantaRenderState createRenderState() { return new SantaRenderState(); }
	@Override public Identifier getTextureLocation(SantaRenderState state) {
		return switch (state.expression) {
			case REST -> REST;
			case SMILE -> SMILE;
			case GRIN -> GRIN;
		};
	}

	@Override public void extractRenderState(Santa santa, SantaRenderState state, float partialTick) {
		super.extractRenderState(santa, state, partialTick);
		state.riding = santa.isPassenger();
		float t = Santa.LAUGH_TICKS - santa.laughTicks() + partialTick;
		// Three chin lifts, with a longer final syllable.
		float beat = t < 10 ? t / 10 : t < 20 ? (t - 10) / 10 : (t - 20) / 15;
		boolean laughing = t < Santa.LAUGH_TICKS;
		state.laugh = laughing ? Mth.sin(beat * Mth.PI) : 0;

		// A slow smile between laughs. During each "ho", open with the chin lift.
		float idle = .5f - .5f * Mth.cos(state.ageInTicks * Mth.TWO_PI / 100f);
		float blend = Math.clamp(Math.min(t, Santa.LAUGH_TICKS - t) / 4f, 0f, 1f);
		float joy = Mth.lerp(blend, idle, state.laugh);
		state.expression = joy < .3f ? SantaRenderState.Expression.REST
				: joy < .8f ? SantaRenderState.Expression.SMILE : SantaRenderState.Expression.GRIN;
		state.grin = Math.clamp((joy - .7f) / .2f, 0f, 1f);
	}
}
