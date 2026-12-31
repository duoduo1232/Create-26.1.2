package com.simibubi.create.foundation.gui.render;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

public record GuiPartialModelRenderState(
	PartialModel partial,
	Matrix3x2f pose,
	double xRot,
	double yRot,
	double zRot,
	int color,
	int x0,
	int y0,
	int x1,
	int y1,
	float scale,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
}
