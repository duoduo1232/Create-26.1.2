package com.simibubi.create.compat.jei.category.animations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;

import net.createmod.catnip.api.client.gui.UIRenderHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.LightCoordsUtil;

import net.neoforged.neoforge.fluids.FluidStack;

public class AnimatedItemDrain extends AnimatedKinetics {

	private FluidStack fluid;

	public AnimatedItemDrain withFluid(FluidStack fluid) {
		this.fluid = fluid;
		return this;
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, int xOffset, int yOffset) {
		org.joml.Matrix3x2fStack ms = graphics.pose();
		ms.pushMatrix();
		ms.translate(xOffset, yOffset);
		int scale = 20;

		blockElement(AllBlocks.ITEM_DRAIN.getDefaultState())
			.rotateBlock(-15.5, 22.5, 0)
			.scale(scale)
			.submit(graphics);

		PoseStack matrixStack = com.simibubi.create.foundation.gui.CreateGuiPose.copy2DToPoseStack(graphics);
		matrixStack.pushPose();
		matrixStack.translate(0, 0, 100);
		matrixStack.mulPose(Axis.XP.rotationDegrees(-15.5f));
		matrixStack.mulPose(Axis.YP.rotationDegrees(22.5f));
		UIRenderHelper.flipForGuiRender(matrixStack);
		matrixStack.scale(scale, scale, scale);
		float from = 2 / 16f;
		float to = 1f - from;
		net.createmod.catnip.platform.CatnipServices.FLUID_RENDERER.renderFluidBox(fluid, from, from, from, to, 3 / 4f, to, net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(), matrixStack, LightCoordsUtil.FULL_BRIGHT, false, true);
		// flush removed in MC 26.1.2

		matrixStack.popPose();
		ms.popMatrix();
	}
}
