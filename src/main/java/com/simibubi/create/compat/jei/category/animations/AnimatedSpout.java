package com.simibubi.create.compat.jei.category.animations;

import java.util.List;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;

import net.createmod.catnip.api.client.animation.AnimationTickHolder;
import net.createmod.catnip.api.client.gui.UIRenderHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

import net.neoforged.neoforge.fluids.FluidStack;

public class AnimatedSpout extends AnimatedKinetics {

	private List<FluidStack> fluids;

	public AnimatedSpout withFluids(List<FluidStack> fluids) {
		this.fluids = fluids;
		return this;
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, int xOffset, int yOffset) {
		org.joml.Matrix3x2fStack ms = graphics.pose();
		ms.pushMatrix();
		ms.translate(xOffset, yOffset);
		int scale = 20;

		blockElement(AllBlocks.SPOUT.getDefaultState())
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);

		float cycle = (AnimationTickHolder.getRenderTime() - offset * 8) % 30;
		float squeeze = cycle < 20 ? Mth.sin((float) (cycle / 20f * Math.PI)) : 0;
		squeeze *= 20;

		ms.pushMatrix();

		blockElement(AllPartialModels.SPOUT_TOP)
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);
		ms.translate(0, -3 * squeeze / 32f);
		blockElement(AllPartialModels.SPOUT_MIDDLE)
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);
		ms.translate(0, -3 * squeeze / 32f);
		blockElement(AllPartialModels.SPOUT_BOTTOM)
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);
		ms.translate(0, -3 * squeeze / 32f);

		ms.popMatrix();

		blockElement(AllBlocks.DEPOT.getDefaultState())
			.atLocal(0, 2, 0)
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);

		AnimatedKinetics.DEFAULT_LIGHTING.apply();
		PoseStack matrixStack = com.simibubi.create.foundation.gui.CreateGuiPose.copy2DToPoseStack(graphics);
		matrixStack.pushPose();
		matrixStack.translate(0, 0, 100);
		matrixStack.mulPose(Axis.XP.rotationDegrees(-15.5f));
		matrixStack.mulPose(Axis.YP.rotationDegrees(22.5f));

		matrixStack.pushPose();
		UIRenderHelper.flipForGuiRender(matrixStack);
		matrixStack.scale(16, 16, 16);
		float from = 3f / 16f;
		float to = 17f / 16f;
		FluidStack fluidStack = fluids.get(0);
		net.createmod.catnip.platform.CatnipServices.FLUID_RENDERER.renderFluidBox(fluidStack, from, from, from, to, to, to, net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(), matrixStack, LightCoordsUtil.FULL_BRIGHT, false, true);
		matrixStack.popPose();

		float width = 1 / 128f * squeeze;
		matrixStack.translate(scale / 2f, scale * 1.5f, scale / 2f);
		UIRenderHelper.flipForGuiRender(matrixStack);
		matrixStack.scale(16, 16, 16);
		matrixStack.translate(-0.5f, 0, -0.5f);
		from = -width / 2 + 0.5f;
		to = width / 2 + 0.5f;
		net.createmod.catnip.platform.CatnipServices.FLUID_RENDERER.renderFluidBox(fluidStack, from, 0, from, to, 2, to, net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(), matrixStack, LightCoordsUtil.FULL_BRIGHT, false, true);
		// flush removed in MC 26.1.2
		// Lighting removed in 26.1.2

		matrixStack.popPose();
		ms.popMatrix();
	}

}
