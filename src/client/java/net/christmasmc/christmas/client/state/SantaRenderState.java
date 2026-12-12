package net.christmasmc.christmas.client.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class SantaRenderState extends LivingEntityRenderState {
	public enum Expression { REST, SMILE, GRIN }

	public Expression expression = Expression.REST;
	public float grin;
	public float laugh;
	public boolean riding;
}
