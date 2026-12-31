package com.simibubi.create.foundation.gui.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.createmod.catnip.api.client.level.SinglePosVirtualBlockGetter;
import net.createmod.catnip.api.client.render.model.BakedModelBufferer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class GuiPartialModelRenderer extends PictureInPictureRenderer<GuiPartialModelRenderState> {

	public GuiPartialModelRenderer(MultiBufferSource.BufferSource bufferSource) {
		super(bufferSource);
	}

	@Override
	public Class<GuiPartialModelRenderState> getRenderStateClass() {
		return GuiPartialModelRenderState.class;
	}

	@Override
	protected void renderToTexture(GuiPartialModelRenderState state, PoseStack poseStack) {
		if (state.partial() == null)
			return;
		BlockStateModel model = state.partial().get();
		if (model == null)
			return;

		BlockState air = Blocks.AIR.defaultBlockState();
		SinglePosVirtualBlockGetter world = SinglePosVirtualBlockGetter.createFullBright();
		world.blockState(air);

		poseStack.pushPose();
		if (state.xRot() != 0 || state.yRot() != 0 || state.zRot() != 0) {
			poseStack.translate(0.5F, 0.5F, 0.5F);
			if (state.xRot() != 0)
				poseStack.mulPose(Axis.XP.rotationDegrees((float) state.xRot()));
			if (state.yRot() != 0)
				poseStack.mulPose(Axis.YP.rotationDegrees((float) state.yRot()));
			if (state.zRot() != 0)
				poseStack.mulPose(Axis.ZP.rotationDegrees((float) state.zRot()));
			poseStack.translate(-0.5F, -0.5F, -0.5F);
		}

		BakedModelBufferer.bufferModel(
			model,
			BlockPos.ZERO,
			world,
			air,
			poseStack,
			(layer, shaded) -> {
				RenderType renderType = layer == ChunkSectionLayer.TRANSLUCENT
					? Sheets.translucentBlockItemSheet()
					: Sheets.cutoutBlockSheet();
				return this.bufferSource.getBuffer(renderType);
			}
		);
		poseStack.popPose();
		this.bufferSource.endBatch();
	}

	@Override
	protected String getTextureLabel() {
		return "create:gui_partial_model";
	}

}
