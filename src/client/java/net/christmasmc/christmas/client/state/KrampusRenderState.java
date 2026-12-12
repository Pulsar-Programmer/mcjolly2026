package net.christmasmc.christmas.client.state;

import net.christmasmc.christmas.entity.KrampusMove;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.Vec3;

public class KrampusRenderState extends LivingEntityRenderState {
	public float swing;
	public KrampusMove move = KrampusMove.IDLE;
	public float moveAge;
	public Vec3 aim = Vec3.ZERO;
	public boolean cross;
	public final ItemStackRenderState prop = new ItemStackRenderState();

	public float progress() {
		return move.windup == 0 ? 0 : Math.min(1, moveAge / move.windup);
	}
}
