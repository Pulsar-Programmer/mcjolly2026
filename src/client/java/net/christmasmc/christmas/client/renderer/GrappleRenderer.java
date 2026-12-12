package net.christmasmc.christmas.client.renderer;

import java.util.ArrayList;
import java.util.List;

import net.christmasmc.christmas.advent.GrapplePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class GrappleRenderer {
	private static final int LATCH = 3, RELEASE = 8, FINISH = 13;
	private static final RenderStateDataKey<List<Chain>> CHAINS = RenderStateDataKey.create();
	private static final List<Shot> active = new ArrayList<>();

	private GrappleRenderer() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(GrapplePayload.TYPE, (shot, context) -> {
			ClientLevel level = context.client().level;
			if (level == null || !(level.getEntity(shot.owner()) instanceof Player owner)) return;
			Entity target = shot.target() == -1 ? null : level.getEntity(shot.target());
			if (target == null && shot.target() != -1) return;
			active.removeIf(previous -> previous.owner == owner);
			active.add(new Shot(owner, target, shot));
			sound(level, owner.getEyePosition(), SoundEvents.FISHING_BOBBER_THROW, .7f, .78f);
			sound(level, owner.getEyePosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), .6f, 1.5f);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> active.clear());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!client.isPaused()) active.removeIf(shot -> shot.tick(client.level));
		});

		LevelRenderEvents.END_EXTRACTION.register(context -> {
			if (active.isEmpty()) return;
			float partial = context.deltaTracker().getGameTimeDeltaPartialTick(false);
			boolean minimal = Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL;
			List<Chain> chains = new ArrayList<>();
			for (Shot shot : active) {
				if (shot.owner.level() != context.level()) continue;
				Vec3 start = shot.hand(context.camera(), partial);
				Vec3 span = shot.anchor(partial).subtract(start);
				if (span.lengthSqr() > 32 * 32) continue; // Teleport during the pull.
				double age = shot.ticks + partial;
				double reach = Math.clamp(Math.min(age / LATCH, (FINISH - age) / (FINISH - RELEASE)), 0, 1);
				double extension = 1 - (1 - reach) * (1 - reach);
				double pulse = minimal ? -1 : (age - LATCH) / (RELEASE - LATCH);
				chains.add(new Chain(start.subtract(context.camera().position()), span.scale(extension), pulse));
			}
			context.levelState().setData(CHAINS, chains);
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			var chains = context.levelState().getData(CHAINS);
			if (chains == null) return;
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(),
					(pose, vertices) -> {
						var mesh = new GrappleMesh(pose, vertices);
						for (Chain chain : chains) mesh.draw(chain.start, chain.span, chain.pulse);
					});
		});
	}

	private record Chain(Vec3 start, Vec3 span, double pulse) {}

	private static final class Shot {
		final Player owner;
		final Entity target;
		final GrapplePayload shot;
		int ticks;

		Shot(Player owner, Entity target, GrapplePayload shot) {
			this.owner = owner;
			this.target = target;
			this.shot = shot;
		}

		Vec3 anchor(float partial) {
			return target == null ? shot.anchor() : target.getPosition(partial).add(shot.anchor());
		}

		Vec3 hand(Camera camera, float partial) {
			int side = (owner.getMainArm() == HumanoidArm.RIGHT) != shot.offHand() ? 1 : -1;
			if (camera.entity() == owner && !camera.isDetached()) {
				return camera.position().add(camera.getNearPlane(camera.getFov())
						.getPointOnPlane(.56f * side, -.57f).scale(12));
			}
			float yaw = (float) Math.toRadians(owner.getPreciseBodyRotation(partial));
			return owner.getEyePosition(partial).add(new Vec3(-.34 * side, -.54, .38).yRot(-yaw));
		}

		boolean tick(ClientLevel level) {
			if (level == null || owner.level() != level || !owner.isAlive() || (target != null && !target.isAlive())) return true;
			if (++ticks == LATCH) {
				Vec3 point = anchor(1);
				sound(level, point, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, .73f);
				sound(level, point, SoundEvents.AMETHYST_BLOCK_CHIME, .85f, 1.6f);
				for (int i = 0; i < 12; i++) {
					double angle = i * Math.PI / 6;
					level.addParticle(i % 2 == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK,
							point.x, point.y, point.z, .14 * Math.cos(angle), .04 + .06 * (i % 3), .14 * Math.sin(angle));
				}
			} else if (ticks == RELEASE) {
				sound(level, owner.getEyePosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, .55f, 1.25f);
			}
			return ticks >= FINISH;
		}
	}

	private static void sound(ClientLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}
}
