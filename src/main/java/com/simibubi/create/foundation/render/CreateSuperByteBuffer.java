package com.simibubi.create.foundation.render;

import org.joml.Matrix3fc;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.api.client.render.SpriteShiftEntry;
import net.createmod.catnip.api.client.render.SuperByteBuffer;
import net.createmod.catnip.api.theme.Color;
import net.minecraft.client.renderer.block.BlockAndTintGetter;

/**
 * Local 26.1.2 adapter combining Catnip 1.0.52 SuperByteBuffer with Flywheel TransformStack
 * so existing Create renderer transform chains stay intact.
 */
public class CreateSuperByteBuffer implements SuperByteBuffer, TransformStack<CreateSuperByteBuffer> {
	private final SuperByteBuffer delegate;
	private final PoseTransformStack transforms;

	public CreateSuperByteBuffer(SuperByteBuffer delegate) {
		this.delegate = delegate;
		this.transforms = TransformStack.of(delegate.getTransforms());
	}

	public static CreateSuperByteBuffer wrap(SuperByteBuffer delegate) {
		return delegate instanceof CreateSuperByteBuffer wrapped ? wrapped : new CreateSuperByteBuffer(delegate);
	}

	public SuperByteBuffer unwrap() {
		return delegate;
	}

	@Override
	public void renderInto(PoseStack ms, VertexConsumer consumer) {
		delegate.renderInto(ms, consumer);
	}

	@Override
	public boolean isEmpty() {
		return delegate.isEmpty();
	}

	@Override
	public PoseStack getTransforms() {
		return delegate.getTransforms();
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self reset() {
		delegate.reset();
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self color(int color) {
		delegate.color(color);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self color(int r, int g, int b, int a) {
		delegate.color(r, g, b, a);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self color(Color color) {
		delegate.color(color);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self disableDiffuse() {
		delegate.disableDiffuse();
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self shiftUV(SpriteShiftEntry entry) {
		delegate.shiftUV(entry);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self shiftUVScrolling(SpriteShiftEntry entry, float scrollV) {
		delegate.shiftUVScrolling(entry, scrollV);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self shiftUVScrolling(SpriteShiftEntry entry, float scrollU, float scrollV) {
		delegate.shiftUVScrolling(entry, scrollU, scrollV);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self shiftUVtoSheet(SpriteShiftEntry entry, float uTarget, float vTarget, int sheetSize) {
		delegate.shiftUVtoSheet(entry, uTarget, vTarget, sheetSize);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self overlay(int overlay) {
		delegate.overlay(overlay);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self light(int packedLight) {
		delegate.light(packedLight);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self useLevelLight(BlockAndTintGetter level) {
		delegate.useLevelLight(level);
		return (Self) this;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <Self extends SuperByteBuffer> Self useLevelLight(BlockAndTintGetter level, org.joml.Matrix4f lightTransform) {
		delegate.useLevelLight(level, lightTransform);
		return (Self) this;
	}

	public CreateSuperByteBuffer useLevelLight(net.minecraft.world.level.BlockAndLightGetter level) {
		delegate.useLevelLight(CreateBlockAndTintGetter.wrap(level));
		return this;
	}

	public CreateSuperByteBuffer useLevelLight(net.minecraft.world.level.BlockAndLightGetter level, org.joml.Matrix4f lightTransform) {
		delegate.useLevelLight(CreateBlockAndTintGetter.wrap(level), lightTransform);
		return this;
	}

	@Override
	public void delete() {
		delegate.delete();
	}

	@Override
	public CreateSuperByteBuffer pushPose() {
		transforms.pushPose();
		return this;
	}

	@Override
	public CreateSuperByteBuffer popPose() {
		transforms.popPose();
		return this;
	}

	@Override
	public CreateSuperByteBuffer mulPose(Matrix4fc pose) {
		transforms.mulPose(pose);
		return this;
	}

	@Override
	public CreateSuperByteBuffer mulNormal(Matrix3fc normal) {
		transforms.mulNormal(normal);
		return this;
	}

	@Override
	public CreateSuperByteBuffer rotateAround(Quaternionfc quaternion, float x, float y, float z) {
		transforms.rotateAround(quaternion, x, y, z);
		return this;
	}

	@Override
	public CreateSuperByteBuffer translate(float x, float y, float z) {
		transforms.translate(x, y, z);
		return this;
	}

	@Override
	public CreateSuperByteBuffer rotate(Quaternionfc quaternion) {
		transforms.rotate(quaternion);
		return this;
	}

	@Override
	public CreateSuperByteBuffer scale(float x, float y, float z) {
		transforms.scale(x, y, z);
		return this;
	}
}
