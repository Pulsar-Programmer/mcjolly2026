package net.christmasmc.christmas.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.block.ChristmasTreeBlock;
import net.christmasmc.christmas.registry.ModBlocks;
import net.minecraft.util.LightCoordsUtil;
import net.christmasmc.christmas.block.ChristmasTreeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class ChristmasTreeRenderer implements BlockEntityRenderer<ChristmasTreeBlockEntity, ChristmasTreeRenderer.State> {
	private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
	private final BlockModelResolver resolver;
	private final BlockModelRenderState star = new BlockModelRenderState();
	private final BlockModelRenderState[] models = new BlockModelRenderState[ModBlocks.ORNAMENTS.size() + 1];

	public ChristmasTreeRenderer(BlockEntityRendererProvider.Context context) {
		resolver = context.blockModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		int tier;
		float starYaw;
		final int[] colors = new int[16];
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ChristmasTreeBlockEntity tree, State state, float partialTick, Vec3 camera,
			ModelFeatureRenderer.CrumblingOverlay overlay) {
		BlockEntityRenderer.super.extractRenderState(tree, state, partialTick, camera, overlay);
		state.tier = tree.getBlockState().getValue(ChristmasTreeBlock.TIER);
		if (state.tier == 2) {
			if (star.isEmpty()) resolver.update(star, AdventContent.TOPPER.defaultBlockState(), BlockDisplayContext.create());
			var offset = camera.subtract(Vec3.atCenterOf(tree.getBlockPos()));
			state.starYaw = (float) Math.atan2(offset.x, offset.z);
		}
		for (int face = 0; face < 4; face++) {
			for (int slot = 0; slot < 4; slot++) {
				int color = tree.color(SIDES[face], slot);
				state.colors[face * 4 + slot] = color;
				if (color != 0 && models[color] == null) {
					var model = new BlockModelRenderState();
					resolver.update(model, ChristmasTreeBlock.ornament(color).defaultBlockState(), BlockDisplayContext.create());
					models[color] = model;
				}
			}
		}
	}

	@Override
	public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
		// A single upright star keeps its five-point silhouette from every side.
		if (state.tier == 2) {
			poses.pushPose();
			poses.translate(.5f, .5f, .5f);
			poses.rotate(Axis.YP, state.starYaw);
			poses.scale(.5f, .5f, .5f);
			poses.translate(-.5f, 0, -.5f);
			star.submit(poses, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			poses.popPose();
		}
		// Pixel offsets from the center of each square foliage layer. Fill opposite corners first.
		float radius = switch (state.tier) { case 0 -> 8; case 1 -> 7; default -> 5; };
		float spacing = radius * .43f;
		for (int i = 0; i < state.colors.length; i++) {
			int color = state.colors[i];
			if (color == 0) continue;
			int slot = i % 4;
			float x = slot == 0 || slot == 3 ? -spacing : spacing;
			float y = state.tier == 0 ? 5 : .5f;
			boolean upper = slot == 1 || slot == 3;
			if (upper) y += state.tier == 2 ? 3.5f : 5;
			float depth = radius + .8f - (upper ? 1 : 0);
			poses.pushPose();
			poses.translate(.5f, 0, .5f);
			poses.rotate(Axis.YP, -(i / 4) * (float) Math.PI / 2);
			poses.translate(x / 16, y / 16, -depth / 16);
			poses.scale(.375f, .375f, .375f);
			poses.translate(-.5f, 0, -.5f);
			models[color].submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poses.popPose();
		}
	}
}
