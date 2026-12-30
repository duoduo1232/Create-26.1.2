package com.simibubi.create.foundation.item;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.mixin.accessor.HumanoidArmorLayerAccessor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public interface LayeredArmorItem extends CustomRenderedArmorItem {
	@OnlyIn(Dist.CLIENT)
	@Override
	default void renderArmorPiece(HumanoidArmorLayer<?, ?, ?> layer, PoseStack poseStack,
								  MultiBufferSource bufferSource, LivingEntity entity, EquipmentSlot slot, int light,
								  HumanoidModel<?> originalModel, ItemStack stack) {
		// MC 26.1.2 handles layered armor textures via data-driven EquipmentAssets and RenderStates.
	}

	// from HumanoidArmorLayer.renderModel
	private void renderModel(PoseStack poseStack, MultiBufferSource bufferSource, int light, Item item,
							 Model model, boolean glint, int color, Identifier armorResource) {
		VertexConsumer vertexconsumer = bufferSource.getBuffer(RenderTypes.armorCutoutNoCull(armorResource));
		model.renderToBuffer(poseStack, vertexconsumer, light, OverlayTexture.NO_OVERLAY, color);
		if (glint)
			model.renderToBuffer(poseStack, bufferSource.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.armorEntityGlint()), light, OverlayTexture.NO_OVERLAY);
	}

	String getArmorTextureLocation(LivingEntity entity, EquipmentSlot slot, ItemStack stack, int layer);
}
