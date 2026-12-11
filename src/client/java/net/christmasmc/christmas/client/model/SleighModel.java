package net.christmasmc.christmas.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.util.Mth;

import net.christmasmc.christmas.client.renderer.SleighRenderer;

public class SleighModel extends EntityModel<BoatRenderState> {
	private final ModelPart chassis;

	public SleighModel(ModelPart root) {
		super(root);
		this.chassis = root.getChild("chassis");
	}

	@Override
	public void setupAnim(BoatRenderState state) {
		super.setupAnim(state);
		var render = (SleighRenderer.State) state;
		this.chassis.xRot = render.bank * Mth.DEG_TO_RAD;
		this.chassis.getChild("gift_sack").visible = render.giftSack;
		this.chassis.getChild("bumper").visible = render.bumper;
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition chassis = mesh.getRoot().addOrReplaceChild("chassis", CubeListBuilder.create(), PartPose.ZERO);

		// The boat renderer's origin is six pixels above the ground, with +X facing forward.
		chassis.addOrReplaceChild("body", Material.WOOD.box(-13, 1, -7, 24, 3, 14), PartPose.ZERO);
		chassis.addOrReplaceChild("floor", Material.WOOD.box(-12, 0, -6, 23, 1, 12), PartPose.ZERO);
		chassis.addOrReplaceChild("dash", Material.RED.box(10, -4, -7, 2, 6, 14),
				PartPose.rotation(0, 0, -0.13f));
		chassis.addOrReplaceChild("dash_rail", Material.GOLD.box(10, -5, -8, 2, 1, 16),
				PartPose.rotation(0, 0, -0.13f));

		bench(chassis, "driver", -3, 8, 5, Material.SHADOW);
		bench(chassis, "passenger", -13, 7, 7, Material.RED);

		side(chassis, "left", -1);
		side(chassis, "right", 1);

		chassis.addOrReplaceChild("bell_mount", Material.BRASS.box(12.1f, -3, -1, 2, 1, 2), PartPose.ZERO);
		chassis.addOrReplaceChild("bell", Material.GOLD.box(12.8f, -2, -1, 2, 2, 2), PartPose.ZERO);
		chassis.addOrReplaceChild("bell_lip", Material.BRASS.box(12.55f, -0.25f, -1.5f, 2.5f, 1, 3), PartPose.ZERO);
		var giftSack = chassis.addOrReplaceChild("gift_sack", Material.SHADOW.box(-18, -7, -5, 6, 8, 10), PartPose.ZERO);
		giftSack.addOrReplaceChild("tied_top", Material.RED.box(-17, -9, -4, 4, 3, 8), PartPose.ZERO);
		giftSack.addOrReplaceChild("gold_tie", Material.GOLD.box(-17, -8, -4.5f, 4, 1, 9), PartPose.ZERO);
		var bumper = chassis.addOrReplaceChild("bumper", Material.BRASS.box(12, -1, -7, 3, 2, 14), PartPose.ZERO);
		bumper.addOrReplaceChild("trim", Material.GOLD.box(14, -1.5f, -7, 1, .65f, 14), PartPose.ZERO);

		return LayerDefinition.create(mesh, 128, 128);
	}

	private static void bench(PartDefinition chassis, String name, int x, int length, int height, Material shell) {
		PartDefinition bench = chassis.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, 0, 0));
		bench.addOrReplaceChild("base", shell.box(0, -1, -7, length, 3, 14), PartPose.ZERO);
		bench.addOrReplaceChild("cushion", Material.GREEN.box(1, -0.5f, -6, length - 1, 1, 12), PartPose.ZERO);
		bench.addOrReplaceChild("back", shell.box(-1, -height, -7, 2, height + 1, 14),
				PartPose.rotation(0, 0, -0.12f));
		bench.addOrReplaceChild("back_pad", Material.GREEN.box(0.5f, 1 - height, -6, 1, height - 1, 12),
				PartPose.rotation(0, 0, -0.12f));
		bench.addOrReplaceChild("crest", Material.GOLD.box(-1.25f, -height - 1, -7, 2.5f, 1, 14),
				PartPose.rotation(0, 0, -0.12f));
	}

	private static void side(PartDefinition chassis, String name, int sign) {
		PartDefinition side = chassis.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(0, 0, sign * 7));

		side.addOrReplaceChild("panel", Material.RED.box(-13, -3, -1, 24, 5, 2), PartPose.ZERO);
		side.addOrReplaceChild("lower_bead", Material.BRASS.box(-13, 1, -1.3f, 24, 1, 2.6f), PartPose.ZERO);
		side.addOrReplaceChild("upper_bead", Material.GOLD.box(-13, -4, -1.25f, 24, 1, 2.5f), PartPose.ZERO);
		side.addOrReplaceChild("swept_rear", Material.RED.box(0, 0, -0.9f, 7, 3, 1.8f),
				PartPose.offsetAndRotation(-13, -7, 0, 0, 0, 0.48f));
		side.addOrReplaceChild("rear_bead", Material.GOLD.box(0, -0.75f, -1.25f, 7, 1, 2.5f),
				PartPose.offsetAndRotation(-13, -7, 0, 0, 0, 0.48f));
		side.addOrReplaceChild("snowflake", Material.IVORY.box(-2, -0.3f, -0.24f, 4, 0.6f, 0.48f)
				.addBox(-0.3f, -2, -0.25f, 0.6f, 4, 0.5f),
				PartPose.offset(-0.5f, -0.75f, sign * 1.04f));
		side.addOrReplaceChild("snowflake_diagonals", Material.IVORY.box(-1.45f, -0.22f, -0.18f, 2.9f, 0.44f, 0.36f)
				.addBox(-0.22f, -1.45f, -0.19f, 0.44f, 2.9f, 0.38f),
				PartPose.offsetAndRotation(-0.5f, -0.75f, sign * 1.04f, 0, 0, Mth.PI / 4));
		side.addOrReplaceChild("studs", Material.GOLD.box(-6, -1.1f, -1.25f, 1, 1, 2.5f)
				.addBox(4, -1.1f, -1.25f, 1, 1, 2.5f), PartPose.ZERO);

		side.addOrReplaceChild("rear_post", Material.WOOD.box(-1, -2, -1, 2, 5, 2),
				PartPose.offsetAndRotation(-8, 3, 0, 0, 0, 0.30f));
		side.addOrReplaceChild("front_post", Material.WOOD.box(-1, -2, -1, 2, 5, 2),
				PartPose.offsetAndRotation(6, 3, 0, 0, 0, -0.30f));
		side.addOrReplaceChild("shoe", Material.BRASS.box(-12, 4.7f, -1.2f, 22, 1.3f, 2.4f), PartPose.ZERO);
		side.addOrReplaceChild("shoe_ridge", Material.GOLD.box(-12, 4.2f, -0.8f, 22, 0.6f, 1.6f), PartPose.ZERO);
		side.addOrReplaceChild("heel", Material.BRASS.box(-4, -0.6f, -1.2f, 4.5f, 1.3f, 2.4f),
				PartPose.offsetAndRotation(-11.75f, 5.35f, 0, 0, 0, 0.45f));
		side.addOrReplaceChild("toe", Material.GOLD.box(-0.5f, -0.65f, -1.2f, 5, 1.3f, 2.4f),
				PartPose.offsetAndRotation(9.6f, 5.35f, 0, 0, 0, -0.42f));
		side.addOrReplaceChild("sweep", Material.GOLD.box(-0.45f, -0.65f, -1.2f, 4.5f, 1.3f, 2.4f),
				PartPose.offsetAndRotation(13.55f, 3.6f, 0, 0, 0, -1.05f));
		side.addOrReplaceChild("curl", Material.GOLD.box(-0.6f, -0.65f, -1.2f, 3.25f, 1.3f, 2.4f),
				PartPose.offsetAndRotation(15.5f, 0.15f, 0, 0, 0, -2.15f));
		side.addOrReplaceChild("finial", Material.BRASS.box(-1, -0.85f, -1.25f, 2, 1.7f, 2.5f),
				PartPose.offset(14.1f, -1.95f, 0));
	}

	private enum Material {
		RED(0, 0), SHADOW(64, 0), WOOD(0, 32), GREEN(0, 64),
		BRASS(0, 96), GOLD(64, 96), IVORY(64, 64);

		private final int u;
		private final int v;

		Material(int u, int v) {
			this.u = u;
			this.v = v;
		}

		private CubeListBuilder box(float x, float y, float z, float width, float height, float depth) {
			return CubeListBuilder.create().texOffs(this.u, this.v).addBox(x, y, z, width, height, depth);
		}
	}
}
