package com.simibubi.create.foundation.gui;

import org.joml.Matrix3x2fStack;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Helper bridging MC 26.1.2 GuiGraphicsExtractor's Matrix3x2fStack for legacy PoseStack GUI snippets.
 */
public final class CreateGuiPose {
	private CreateGuiPose() {}

	public static PoseStack of(GuiGraphicsExtractor graphics) {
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
