package net.christmasmc.christmas.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import net.christmasmc.christmas.ChristmasMod;
import net.christmasmc.christmas.client.ModModelLayers;
import net.christmasmc.christmas.client.model.ElfModel;
import net.christmasmc.christmas.client.state.ElfRenderState;
import net.christmasmc.christmas.entity.ElfEntity;

public class ElfRenderer extends MobRenderer<ElfEntity, ElfRenderState, ElfModel> {
	private static final Identifier TEXTURE = ChristmasMod.id("textures/entity/elf.png");

	public ElfRenderer(EntityRendererProvider.Context context) {
		super(context, new ElfModel(context.bakeLayer(ModModelLayers.ELF)), 0.3f);
	}

	@Override
	public ElfRenderState createRenderState() {
		return new ElfRenderState();
	}

	@Override
	public Identifier getTextureLocation(ElfRenderState state) {
		return TEXTURE;
	}
}
