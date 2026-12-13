package net.christmasmc.christmas.client.model;

import net.christmasmc.christmas.client.state.KrampusRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class KrampusAnimations {
	private KrampusAnimations() {}

	static void pose(KrampusRenderState state, ModelPart head, ModelPart right, ModelPart left, ModelPart hoof) {
		float age = state.moveAge;
		float t = state.progress();
		float lift = 1 - (1 - t) * (1 - t);
		float tremor = Mth.sin(age * 1.8f) * t * .05f;
		switch (state.move) {
			case CHAIN -> {
				right.xRot = -2.6f * lift + 1.1f * t * t * t * t;
				right.zRot = .3f + .35f * Mth.sin(age * .42f);
				left.xRot = -.9f * lift;
				head.xRot -= .22f * Mth.sin(t * Mth.PI);
			}
			case CHARGE -> {
				head.xRot = .95f * lift + tremor;
				right.xRot = left.xRot = .95f * lift;
				right.zRot = .5f;
				left.zRot = -.5f;
				if (t < 1) hoof.xRot = .55f * Mth.sin(age * .8f);
			}
			case QUAKE, HELLFIRE -> {
				float strike = Math.clamp((age - state.move.windup + 3) / 3, 0, 1);
				float settle = Math.clamp((age - state.move.windup) / 14, 0, 1);
				hoof.xRot = -1.35f * lift * (1 - strike);
				right.xRot = left.xRot = (-2.9f * lift + 2.2f * strike) * (1 - settle);
				head.xRot += (-.45f * lift + 1.1f * strike) * (1 - settle);
			}
			case SUMMON, CROWN, COAL, TOLL_IN, TOLL_OUT, RITUAL -> {
				head.xRot = -.55f * lift;
				right.xRot = left.xRot = -2.4f * lift + tremor;
				right.zRot = .12f - .94f * lift;
				left.zRot = -right.zRot;
			}
			case STAGGER -> {
				float slump = Math.min(1, age / 3) * Math.min(1, (1 - t) * 5);
				head.xRot = 1.05f * slump;
				head.zRot = Mth.sin(age * .35f) * .25f * slump;
				right.xRot = left.xRot = -.35f * slump;
			}
			case RECOVER -> {
				head.xRot += .45f * (1 - lift);
				right.xRot = left.xRot = -.9f * (1 - lift);
			}
		}
	}
}
