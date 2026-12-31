package com.simibubi.create.foundation.render;

import java.util.function.Supplier;

import org.apache.commons.lang3.tuple.Pair;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.api.client.render.CachedBuffers;
import net.createmod.catnip.api.client.render.SuperBufferFactory;
import net.createmod.catnip.api.client.render.SuperByteBufferCache;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Local 26.1.2 wrapper restoring Catnip 1.x CachedBuffers partial-model helpers
 * and wrapping results in {@link CreateSuperByteBuffer} for fluent TransformStack calls.
 */
public final class CreateCachedBuffers {
	public static final SuperByteBufferCache.Compartment<PartialModel> PARTIAL = new SuperByteBufferCache.Compartment<>();
	public static final SuperByteBufferCache.Compartment<Pair<Direction, PartialModel>> DIRECTIONAL_PARTIAL = new SuperByteBufferCache.Compartment<>();

	private CreateCachedBuffers() {}

	public static CreateSuperByteBuffer block(BlockState toRender) {
		return CreateSuperByteBuffer.wrap(CachedBuffers.block(toRender));
	}

	public static CreateSuperByteBuffer block(SuperByteBufferCache.Compartment<BlockState> key, BlockState toRender) {
		return CreateSuperByteBuffer.wrap(CachedBuffers.block(key, toRender));
	}

	public static CreateSuperByteBuffer partial(PartialModel partial, BlockState referenceState) {
		return CreateSuperByteBuffer.wrap(CachedBuffers.blockStateModel(partial.get(), referenceState));
	}

	public static CreateSuperByteBuffer partialFacing(PartialModel partial, BlockState referenceState) {
		Direction facing = referenceState.getValue(BlockStateProperties.FACING);
		return partialFacing(partial, referenceState, facing);
	}

	public static CreateSuperByteBuffer partialFacing(PartialModel partial, BlockState referenceState, Direction facing) {
		return partialDirectional(partial, referenceState, facing, CachedBuffers.rotateToFace(facing));
	}

	public static CreateSuperByteBuffer partialFacingVertical(PartialModel partial, BlockState referenceState, Direction facing) {
		return partialDirectional(partial, referenceState, facing, CachedBuffers.rotateToFaceVertical(facing));
	}

	public static CreateSuperByteBuffer partialDirectional(PartialModel partial, BlockState referenceState, Direction dir,
		Supplier<PoseStack> modelTransform) {
		return CreateSuperByteBuffer.wrap(SuperByteBufferCache.getInstance()
			.get(DIRECTIONAL_PARTIAL, Pair.of(dir, partial),
				() -> SuperBufferFactory.getInstance()
					.createForBlock(partial.get(), referenceState, modelTransform.get())));
	}

	public static Supplier<PoseStack> rotateToFace(Direction facing) {
		return CachedBuffers.rotateToFace(facing);
	}

	public static Supplier<PoseStack> rotateToFaceVertical(Direction facing) {
		return CachedBuffers.rotateToFaceVertical(facing);
	}
}
