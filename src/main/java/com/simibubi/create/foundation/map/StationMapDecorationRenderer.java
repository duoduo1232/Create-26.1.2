package com.simibubi.create.foundation.map;

import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.MapRenderState.MapDecorationRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.map.IMapDecorationRenderer;

public class StationMapDecorationRenderer implements IMapDecorationRenderer {
	@Override
	public boolean render(MapDecorationRenderState decoration, PoseStack poseStack, SubmitNodeCollector collector,
		MapRenderState mapState, TextureAtlas mapAtlas, boolean inItemFrame, int packedLight, int index) {
		poseStack.pushPose();
		poseStack.translate(decoration.x / 2D + 64.0, decoration.y / 2D + 64.0, -0.02D);
		poseStack.pushPose();
		poseStack.translate(0.5f, 0f, 0);
		poseStack.scale(4.5F, 4.5F, 3.0F);
		TextureAtlasSprite sprite = decoration.atlasSprite;
		if (sprite != null) {
			float u0 = sprite.getU0();
			float v0 = sprite.getV0();
			float u1 = sprite.getU1();
			float v1 = sprite.getV1();
			float zOffset = -0.001f;
			collector.submitCustomGeometry(poseStack, net.minecraft.client.renderer.rendertype.RenderTypes.text(sprite.atlasLocation()), (pose, buffer) -> {
				Matrix4f mat = pose.pose();
				buffer.addVertex(mat, -1.0F, 1.0F, index * zOffset).setColor(-1).setUv(u0, v0).setLight(packedLight);
				buffer.addVertex(mat, 1.0F, 1.0F, index * zOffset).setColor(-1).setUv(u1, v0).setLight(packedLight);
				buffer.addVertex(mat, 1.0F, -1.0F, index * zOffset).setColor(-1).setUv(u1, v1).setLight(packedLight);
				buffer.addVertex(mat, -1.0F, -1.0F, index * zOffset).setColor(-1).setUv(u0, v1).setLight(packedLight);
			});
		}
		poseStack.popPose();
		if (decoration.name != null) {
			Font font = Minecraft.getInstance().font;
			Component component = decoration.name;
			float width = (float) font.width(component);
			poseStack.pushPose();
			poseStack.translate(0, 6.0D, -0.005F);
			poseStack.scale(0.8f, 0.8f, 1.0F);
			poseStack.translate(-width / 2f + .5f, 0, 0);
			collector.submitText(poseStack, 0.0F, 0.0F, component.getVisualOrderText(), false, Font.DisplayMode.NORMAL, packedLight, -1, Integer.MIN_VALUE, 0);
			poseStack.popPose();
		}
		poseStack.popPose();
		return true;
	}
}
