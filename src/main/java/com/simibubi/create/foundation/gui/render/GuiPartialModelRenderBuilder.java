package com.simibubi.create.foundation.gui.render;

import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.api.client.gui.element.GuiGameElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

public class GuiPartialModelRenderBuilder extends GuiGameElement.GuiRenderBuilder {

	protected final PartialModel partial;

	public GuiPartialModelRenderBuilder(PartialModel partial) {
		this.partial = partial;
	}

	@Override
	public void submit(GuiGraphicsExtractor graphics) {
		if (partial == null)
			return;
		Matrix3x2fStack pose = graphics.pose();
		prepareMatrix(pose);
		transformMatrix(pose);
		submitModel(graphics);
		cleanUpMatrix(pose);
	}

	protected void submitModel(GuiGraphicsExtractor graphics) {
		graphics.submitPictureInPictureRenderState(new GuiPartialModelRenderState(
			partial,
			new Matrix3x2f(graphics.pose()),
			xRot,
			yRot,
			zRot,
			ARGB.color(255, this.color),
			0,
			0,
			16,
			16,
			1.0F,
			null,
			null
		));
	}

}
