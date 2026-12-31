package com.simibubi.create.compat.jei.category.animations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;

import net.createmod.catnip.api.client.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class AnimatedMixer extends AnimatedKinetics {

	@Override
	public void draw(GuiGraphicsExtractor graphics, int xOffset, int yOffset) {
		org.joml.Matrix3x2fStack matrixStack = graphics.pose();
		matrixStack.pushMatrix();
		matrixStack.translate(xOffset, yOffset);
		int scale = 23;

		blockElement(cogwheel())
			.rotateBlock(-15.5, 22.5 + getCurrentAngle() * 2, 0)
			.atLocal(0, 0, 0)
			.scale(scale)
			.submit(graphics);

		blockElement(AllBlocks.MECHANICAL_MIXER.getDefaultState())
			.rotateBlock(-15.5, 22.5, 0)
			.atLocal(0, 0, 0)
			.scale(scale)
			.submit(graphics);

		float animation = ((Mth.sin(AnimationTickHolder.getRenderTime() / 32f) + 1) / 5) + .5f;

		blockElement(AllPartialModels.MECHANICAL_MIXER_POLE)
			.rotateBlock(-15.5, 22.5, 0)
			.atLocal(0, animation, 0)
			.scale(scale)
			.submit(graphics);

		blockElement(AllPartialModels.MECHANICAL_MIXER_HEAD)
			.rotateBlock(-15.5, 22.5 + getCurrentAngle() * 4, 0)
			.atLocal(0, animation, 0)
			.scale(scale)
			.submit(graphics);

		blockElement(AllBlocks.BASIN.getDefaultState())
			.rotateBlock(-15.5, 22.5, 0)
			.atLocal(0f, 1.65f, 0f)
			.scale(scale)
			.submit(graphics);

		matrixStack.popMatrix();
	}

}
