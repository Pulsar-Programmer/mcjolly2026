package net.christmasmc.christmas.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.SleighModel;

public class SleighRenderer extends AbstractBoatRenderer {
	private static final net.minecraft.resources.Identifier TEXTURE = ChristmasMod.id("textures/entity/sleigh.png");
	private final SleighModel model;
	private final Model.Simple waterMask;

	public SleighRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.model = new SleighModel(context.bakeLayer(ModModelLayers.SLEIGH));
		MeshDefinition mask = new MeshDefinition();
		mask.getRoot().addOrReplaceChild("mask", CubeListBuilder.create().addBox(-12, 0, -6, 22, 0, 12), PartPose.ZERO);
		this.waterMask = new Model.Simple(LayerDefinition.create(mask, 128, 128).bakeRoot(), texture -> RenderTypes.waterMask());
	}

	@Override
	protected net.minecraft.client.renderer.rendertype.RenderType renderType() {
		return RenderTypes.entityCutoutNoCull(TEXTURE);
	}

	@Override
	protected SleighModel model() {
		return this.model;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(AbstractBoat sleigh, BoatRenderState state, float partialTick) {
		super.extractRenderState(sleigh, state, partialTick);
		float turn = Mth.wrapDegrees(sleigh.getYRot() - sleigh.yRotO);
		double speed = sleigh.position().subtract(sleigh.oldPosition()).horizontalDistance();
		if (sleigh instanceof net.christmasmc.christmas.entity.SleighEntity holiday) {
			((State) state).giftSack = holiday.showsGiftSack();
			((State) state).bumper = holiday.showsBumper();
		}
		((State) state).bank = sleigh.isInWater() ? 0 : Math.clamp(turn, -7, 7) * (float) Math.min(speed * 2, 1);
	}

	@Override
	protected void submitTypeAdditions(BoatRenderState state, PoseStack poses, SubmitNodeCollector collector, int light) {
		if (!state.isUnderWater) {
			collector.submitModel(this.waterMask, Unit.INSTANCE, poses, RenderTypes.waterMask(), light,
					OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		}
	}

	public static class State extends BoatRenderState {
		public float bank;
		public boolean giftSack;
		public boolean bumper;
	}
}
