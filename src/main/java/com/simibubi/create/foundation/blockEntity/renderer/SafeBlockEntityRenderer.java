package com.simibubi.create.foundation.blockEntity.renderer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.CachedRenderBBBlockEntity;
import com.simibubi.create.foundation.mixin.accessor.LevelRendererAccessor;

import net.createmod.ponder.api.client.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class SafeBlockEntityRenderer<T extends BlockEntity>
	implements BlockEntityRenderer<T, SafeBlockEntityRenderer.SafeBlockEntityRenderState<T>> {

	public static class SafeBlockEntityRenderState<T extends BlockEntity> extends BlockEntityRenderState {
		@Nullable
		public T blockEntity;
		public float partialTicks;
	}

	@Override
	public SafeBlockEntityRenderState<T> createRenderState() {
		return new SafeBlockEntityRenderState<>();
	}

	@Override
	public void extractRenderState(T be, SafeBlockEntityRenderState<T> state, float partialTicks, Vec3 cameraPos,
		@Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderState.extractBase(be, state, breakProgress);
		state.blockEntity = be;
		state.partialTicks = partialTicks;
	}

	@Override
	public final void submit(SafeBlockEntityRenderState<T> state, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		T be = state.blockEntity;
		if (be == null || isInvalid(be))
			return;
		MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
		renderSafe(be, state.partialTicks, ms, bufferSource, state.lightCoords, OverlayTexture.NO_OVERLAY);
	}

	protected abstract void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource bufferSource, int light,
		int overlay);

	public boolean isInvalid(T be) {
		return !be.hasLevel() || be.getBlockState()
			.getBlock() == Blocks.AIR;
	}

	public boolean shouldCullItem(Vec3 itemPos, Level level) {
		if (level instanceof PonderLevel)
			return false;

		LevelRendererAccessor accessor = (LevelRendererAccessor) Minecraft.getInstance().levelRenderer;
		Frustum frustum = accessor.create$getCapturedFrustum() != null ?
			accessor.create$getCapturedFrustum() :
			accessor.create$getCullingFrustum();

		AABB itemBB = new AABB(
			itemPos.x - 0.25,
			itemPos.y - 0.25,
			itemPos.z - 0.25,
			itemPos.x + 0.25,
			itemPos.y + 0.25,
			itemPos.z + 0.25
		);

		return !frustum.isVisible(itemBB);
	}

	@Override
	public @NotNull AABB getRenderBoundingBox(@NotNull T blockEntity) {
		if (blockEntity instanceof CachedRenderBBBlockEntity cbe)
			return cbe.getRenderBoundingBox();

		return BlockEntityRenderer.super.getRenderBoundingBox(blockEntity);
	}
}
