package com.simibubi.create.foundation.render;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Isolates virtual BlockEntity and static item submissions into a local {@link SubmitNodeStorage}
 * and immediately flushes them into the caller's {@link MultiBufferSource}, avoiding cross-stage
 * leakage into {@code mc.gameRenderer.getSubmitNodeStorage()}.
 */
public final class VirtualSubmitNodeFlusher {

	private VirtualSubmitNodeFlusher() {}

	public static void flush(MultiBufferSource targetBuffer, Consumer<SubmitNodeStorage> submitter) {
		Minecraft mc = Minecraft.getInstance();
		SubmitNodeStorage localStorage = new SubmitNodeStorage();
		submitter.accept(localStorage);

		MultiBufferSource.BufferSource bufferSource = targetBuffer instanceof MultiBufferSource.BufferSource bs
			? bs
			: new DelegatingBufferSource(targetBuffer);

		try (FeatureRenderDispatcher dispatcher = new FeatureRenderDispatcher(
			localStorage,
			mc.getModelManager(),
			bufferSource,
			mc.getAtlasManager(),
			mc.renderBuffers().outlineBufferSource(),
			mc.renderBuffers().crumblingBufferSource(),
			mc.font,
			mc.gameRenderer.getGameRenderState()
		)) {
			dispatcher.renderAllFeatures();
		}
	}

	private static final class DelegatingBufferSource extends MultiBufferSource.BufferSource {

		private final MultiBufferSource delegate;

		DelegatingBufferSource(MultiBufferSource delegate) {
			super(null, new Object2ObjectLinkedOpenHashMap<>());
			this.delegate = delegate;
		}

		@Override
		public VertexConsumer getBuffer(RenderType renderType) {
			return delegate.getBuffer(renderType);
		}

		@Override
		public void endLastBatch() {
			// Caller owns flushing of the delegated MultiBufferSource.
		}

		@Override
		public void endBatch() {
			// Caller owns flushing of the delegated MultiBufferSource.
		}

		@Override
		public void endBatch(RenderType renderType) {
			// Caller owns flushing of the delegated MultiBufferSource.
		}
	}

}
