package net.christmasmc.christmas.client.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ReindeerRenderState extends LivingEntityRenderState {
	/** True for calves, which are drawn at half size. */
	public boolean calf;
	public boolean redNosed;
	public boolean tamed;
	public boolean bell;
	public boolean harness;
}
