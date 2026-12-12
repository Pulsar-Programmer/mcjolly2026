package net.christmasmc.christmas.client.renderer;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.ElfModel;
import net.christmasmc.christmas.client.state.ElfRenderState;
import net.christmasmc.christmas.entity.ElfEntity;

public class ElfRenderer extends MobRenderer<ElfEntity, ElfRenderState, ElfModel> {
	private final Identifier texture;
	private final float size;

	public ElfRenderer(EntityRendererProvider.Context context) {
		this(context, "elf", 1);
	}

	public ElfRenderer(EntityRendererProvider.Context context, String skin, float size) {
		this(context, skin, size, ModModelLayers.ELF);
	}

	public ElfRenderer(EntityRendererProvider.Context context, String skin, float size, ModelLayerLocation layer) {
		super(context, new ElfModel(context.bakeLayer(layer)), 0.3f * size);
		this.texture = ChristmasMod.id("textures/entity/" + skin + ".png");
		this.size = size;
	}

	@Override protected void scale(ElfRenderState state, com.mojang.blaze3d.vertex.PoseStack poses) {
		poses.scale(size, size, size);
	}

	@Override
	public ElfRenderState createRenderState() {
		return new ElfRenderState();
	}

	@Override
	public Identifier getTextureLocation(ElfRenderState state) {
		return texture;
	}
}
