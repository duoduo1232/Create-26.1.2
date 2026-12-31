package com.simibubi.create.foundation.gui;

import org.joml.Matrix3x2fStack;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Helper operating directly on MC 26.1.2 {@link GuiGraphicsExtractor#pose()} ({@link Matrix3x2fStack})
 * for 2D GUI transformations, plus explicit 2D-to-3D {@link PoseStack} conversion when submitting to
 * {@code MultiBufferSource}/{@code VertexConsumer} renderers.
 */
public final class CreateGuiPose {
	private CreateGuiPose() {}

	public static Matrix3x2fStack pose(GuiGraphicsExtractor graphics) {
		return graphics.pose();
	}

	public static void push(GuiGraphicsExtractor graphics) {
		graphics.pose().pushMatrix();
	}

	public static void pop(GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	public static void translate(GuiGraphicsExtractor graphics, float x, float y) {
		graphics.pose().translate(x, y);
	}

	public static void translate(GuiGraphicsExtractor graphics, double x, double y) {
		graphics.pose().translate((float) x, (float) y);
	}

	public static void scale(GuiGraphicsExtractor graphics, float x, float y) {
		graphics.pose().scale(x, y);
	}

	public static void scale(GuiGraphicsExtractor graphics, float scale) {
		graphics.pose().scale(scale, scale);
	}

	public static void rotateDegrees(GuiGraphicsExtractor graphics, float degrees) {
		graphics.pose().rotate((float) Math.toRadians(degrees));
	}

	public static void rotateRadians(GuiGraphicsExtractor graphics, float radians) {
		graphics.pose().rotate(radians);
	}

	/**
	 * Copies the current 2D GUI matrix from {@code graphics.pose()} into a new 3D {@link PoseStack}.
	 * Only for direct 3D {@code MultiBufferSource}/{@code VertexConsumer} calls (not for 2D GUI widgets).
	 */
	public static PoseStack copy2DToPoseStack(GuiGraphicsExtractor graphics) {
		PoseStack ps = new PoseStack();
		Matrix3x2fStack m = graphics.pose();
		ps.last().pose().set(
			m.m00, m.m01, 0, 0,
			m.m10, m.m11, 0, 0,
			0, 0, 1, 0,
			m.m20, m.m21, 0, 1
		);
		return ps;
	}
}
