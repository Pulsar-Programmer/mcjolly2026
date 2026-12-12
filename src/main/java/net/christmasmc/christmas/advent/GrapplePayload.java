package net.christmasmc.christmas.advent;

import net.christmasmc.christmas.ChristmasMod;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

// A block anchor is absolute. A moving anchor is relative to the entity's feet.
public record GrapplePayload(int owner, boolean offHand, int target, Vec3 anchor) implements CustomPacketPayload {
	public static final Type<GrapplePayload> TYPE = new Type<>(ChristmasMod.id("grapple"));
	public static final StreamCodec<RegistryFriendlyByteBuf, GrapplePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, GrapplePayload::owner, ByteBufCodecs.BOOL, GrapplePayload::offHand,
			ByteBufCodecs.VAR_INT, GrapplePayload::target, Vec3.STREAM_CODEC, GrapplePayload::anchor, GrapplePayload::new);

	@Override public Type<GrapplePayload> type() { return TYPE; }

	static void broadcast(ServerPlayer player, InteractionHand hand, EntityHitResult hit, Vec3 end) {
		var shot = new GrapplePayload(player.getId(), hand == InteractionHand.OFF_HAND,
				hit == null ? -1 : hit.getEntity().getId(),
				hit == null ? end : hit.getLocation().subtract(hit.getEntity().position()));
		shot.send(player);
		for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
			if (viewer != player) shot.send(viewer);
		}
	}

	private void send(ServerPlayer viewer) {
		if (ServerPlayNetworking.canSend(viewer, TYPE)) ServerPlayNetworking.send(viewer, this);
	}
}
