package net.christmasmc.christmas.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.advent.AdventContent;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.KrampusModel;
import net.christmasmc.christmas.client.state.KrampusRenderState;
import net.christmasmc.christmas.entity.KrampusEntity;
import net.christmasmc.christmas.entity.KrampusMove;
import net.christmasmc.christmas.registry.ModItems;

public class KrampusRenderer extends MobRenderer<KrampusEntity, KrampusRenderState, KrampusModel> {
	private final Identifier texture;
	private final boolean rex;

	public KrampusRenderer(EntityRendererProvider.Context context) {
		this(context, "krampus");
	}

	public KrampusRenderer(EntityRendererProvider.Context context, String skin) {
		super(context, new KrampusModel(context.bakeLayer(ModModelLayers.KRAMPUS)), 0.8f);
		this.texture = ChristmasMod.id("textures/entity/" + skin + ".png");
		this.rex = skin.equals("krampus_rex");
	}

	@Override
	public KrampusRenderState createRenderState() {
		return new KrampusRenderState();
	}

	@Override
	protected void scale(KrampusRenderState state, PoseStack poses) {
		if (rex) poses.scale(1.15f, 1.12f, 1.15f);
	}

	@Override
	protected AABB getBoundingBoxForCulling(KrampusEntity entity, float tickProgress) {
		AABB box = super.getBoundingBoxForCulling(entity, tickProgress);
		return switch (entity.move()) {
			case COAL, CHAIN -> box.minmax(AABB.ofSize(entity.aim().add(0, 3, 0), 11, 7, 11));
			case SUMMON, CROWN, TOLL_IN, TOLL_OUT, RITUAL -> box.inflate(2);
			default -> box;
		};
	}

	@Override
	public void extractRenderState(KrampusEntity entity, KrampusRenderState state, float tickProgress) {
		super.extractRenderState(entity, state, tickProgress);
		state.swing = entity.getSwingAnimation(tickProgress);
		state.move = entity.isAlive() ? entity.move() : KrampusMove.IDLE;
		state.moveAge = entity.moveAge() + tickProgress;
		state.cross = rex || entity.phase() > 0;
		// Item components bind after renderer construction. Resolve props only in a live world.
		ItemStack prop = switch (state.move) {
			case CHAIN -> ModItems.KRAMPUS_CHAIN.getDefaultInstance();
			case COAL -> AdventContent.CURSED_COAL.getDefaultInstance();
			case SUMMON, CROWN, TOLL_OUT, TOLL_IN, RITUAL -> AdventContent.GOLDEN_BELL.getDefaultInstance();
			default -> ItemStack.EMPTY;
		};
		state.prop.clear();
		if (!prop.isEmpty()) {
			state.aim = entity.aim().subtract(state.x, state.y, state.z);
			itemModelResolver.updateForLiving(state.prop, prop, ItemDisplayContext.NONE, entity);
		}
	}

	@Override
	public void submit(KrampusRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poses, collector, camera);
		if (state.prop.isEmpty() || state.isInvisible) return;
		float t = state.progress();
		switch (state.move) {
			case COAL -> {
				for (Vec3 mark : KrampusMove.coalMarks(state.aim, state.cross)) {
					prop(state, poses, collector, camera, mark.add(0, KrampusMove.coalHeight(t), 0),
							.85f, state.moveAge * .17f);
				}
			}
			case CHAIN -> {
				// Unspool from the raised fist, then snap taut over the last few ticks.
				Vec3 hand = Vec3.directionFromRotation(0, state.bodyRot + 90).scale(.72)
						.add(0, 1.9 + .55 * Math.sin(t * Math.PI), 0);
				Vec3 end = hand.lerp(state.aim.add(0, .9, 0), .3 * t + .7 * Math.pow(t, 5));
				int links = (int) Math.ceil(hand.distanceTo(end) * 2);
				for (int i = 1; i <= links; i++) {
					double u = (double) i / links;
					Vec3 link = hand.lerp(end, u).add(0, -.5 * Math.sin(Math.PI * u) * (1 - t), 0);
					prop(state, poses, collector, camera, link, .48f, i % 2 == 0 ? .45f : -.45f);
				}
			}
			case SUMMON, CROWN, TOLL_OUT, TOLL_IN, RITUAL -> {
				boolean ritual = state.move == KrampusMove.RITUAL;
				for (int i = 0; i < (ritual ? 6 : 3); i++) {
					double angle = i * Math.TAU / (ritual ? 6 : 3) + state.moveAge * .08;
					double radius = ritual ? 2.5 - t * 1.5 : 1.4;
					Vec3 pos = new Vec3(Math.cos(angle) * radius, 2.8 + .32 * Math.sin(angle * 2) + t, Math.sin(angle) * radius);
					prop(state, poses, collector, camera, pos, .8f, .4f * (float) Math.sin(state.moveAge * .45));
				}
			}
		}
	}

	private static void prop(KrampusRenderState state, PoseStack poses, SubmitNodeCollector collector,
			CameraRenderState camera, Vec3 pos, float scale, float roll) {
		poses.pushPose();
		poses.translate(pos.x, pos.y, pos.z);
		poses.rotate(camera.orientation);
		poses.rotate(Axis.ZP, roll);
		poses.scale(scale, scale, scale);
		state.prop.submit(poses, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		poses.popPose();
	}

	@Override
	public Identifier getTextureLocation(KrampusRenderState state) {
		return texture;
	}
}
