package com.simibubi.create.content.kinetics.motor;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.api.client.render.CachedBuffers;
import com.simibubi.create.foundation.render.CreateSuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

public class CreativeMotorRenderer extends KineticBlockEntityRenderer<CreativeMotorBlockEntity> {

	public CreativeMotorRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected CreateSuperByteBuffer getRotatedModel(CreativeMotorBlockEntity be, BlockState state) {
		return com.simibubi.create.foundation.render.CreateCachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state);
	}

}
