package net.christmasmc.christmas.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import net.christmasmc.christmas.advent.AdventContent;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.TransformCopyingModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class FestiveHeadwear implements ArmorRenderer {
	private final EquipmentLayerRenderer equipment;
	private final Model<HumanoidRenderState> model;

	private FestiveHeadwear(EquipmentLayerRenderer equipment, CubeListBuilder cubes) {
		this.equipment = equipment;
		var mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("head", cubes, PartPose.ZERO);
		this.model = new Model<>(LayerDefinition.create(mesh, 64, 32).bakeRoot(), RenderTypes::armorCutoutNoCull) {};
	}

	public static void register() {
		ArmorRenderer.register(context -> new FestiveHeadwear(context.getEquipmentRenderer(), santaHat()), AdventContent.SANTA_HAT);
		ArmorRenderer.register(context -> new FestiveHeadwear(context.getEquipmentRenderer(), antlerCrown()), AdventContent.ANTLER_CROWN);
	}

	@Override
	public void render(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, HumanoidRenderState state,
			EquipmentSlot slot, int light, HumanoidModel<HumanoidRenderState> parent) {
		var equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != slot || equippable.assetId().isEmpty()) return;
		equipment.renderLayers(EquipmentClientInfo.LayerType.HUMANOID, equippable.assetId().get(),
				TransformCopyingModel.create(parent, model, false), Pair.of(state, state), stack, pose, collector,
				light, state.outlineColor);
	}

	// UVs are painted in tools/advent_armor.py.
	private static CubeListBuilder santaHat() {
		return CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -7.75f, -4, 8, 2, 8, new CubeDeformation(.65f))
				.texOffs(32, 0).addBox(-3.5f, -11.5f, -3.5f, 7, 3, 7, new CubeDeformation(.55f))
				.texOffs(0, 10).addBox(-1.5f, -13.5f, -2, 4, 2, 4)
				.texOffs(52, 10).addBox(2, -12.75f, -1.5f, 3, 3, 3)
				.texOffs(56, 16).addBox(4.75f, -11.25f, -2.75f, 2, 2, 2, new CubeDeformation(.15f));
	}

	private static CubeListBuilder antlerCrown() {
		return CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -6.75f, -4, 8, 1, 8, new CubeDeformation(.65f))
				.texOffs(58, 0).addBox(-1, -7.5f, -5.25f, 2, 2, 1)
				.texOffs(32, 0).addBox(3.25f, -9.5f, 0, 2, 4, 2)
				.texOffs(50, 0).addBox(5.25f, -9.5f, 0, 2, 1, 2)
				.texOffs(40, 0).addBox(6.25f, -13.25f, 0, 1, 4, 2)
				.texOffs(46, 0).addBox(3.25f, -11.75f, 0, 1, 3, 1)
				.mirror()
				.texOffs(32, 0).addBox(-5.25f, -9.5f, 0, 2, 4, 2)
				.texOffs(50, 0).addBox(-7.25f, -9.5f, 0, 2, 1, 2)
				.texOffs(40, 0).addBox(-7.25f, -13.25f, 0, 1, 4, 2)
				.texOffs(46, 0).addBox(-4.25f, -11.75f, 0, 1, 3, 1);
	}
}
