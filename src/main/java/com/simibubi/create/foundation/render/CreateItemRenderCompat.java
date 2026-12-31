package com.simibubi.create.foundation.render;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * MC 26.1.2 item rendering bridge replacing removed {@code ItemRenderer} methods
 * using {@code ItemModelResolver}, {@link ItemStackRenderState}, and {@code SubmitNodeStorage}.
 */
public final class CreateItemRenderCompat {
	private CreateItemRenderCompat() {}

	public static boolean isGui3d(ItemStack stack, @Nullable Level level) {
		if (stack.isEmpty()) return false;
		ItemStackRenderState state = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver()
			.updateForTopItem(state, stack, ItemDisplayContext.GUI, level, null, 0);
		return state.usesBlockLight();
	}

	public static void renderStatic(ItemStack stack, ItemDisplayContext ctx, int light, int overlay,
		PoseStack ms, MultiBufferSource buffer, @Nullable Level level, int seed) {
		if (stack.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		ItemStackRenderState state = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(state, stack, ctx, level, null, seed);
		if (!state.isEmpty()) {
			VirtualSubmitNodeFlusher.flush(buffer, storage -> state.submit(ms, storage, light, overlay, 0));
		}
	}

	public static List<BakedQuad> getQuads(BlockStateModel model, @Nullable Direction side, RandomSource random) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		model.collectParts(random, parts);
		List<BakedQuad> quads = new ArrayList<>();
		for (BlockStateModelPart part : parts) {
			quads.addAll(part.getQuads(side));
		}
		return quads;
	}

	public static void renderBlockStateModel(BlockStateModel model, PoseStack ms, VertexConsumer consumer,
		int light, int overlay, RandomSource random) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		model.collectParts(random, parts);
		PoseStack.Pose pose = ms.last();
		QuadInstance quadInstance = new QuadInstance();
		quadInstance.setColor(0xFFFFFFFF);
		quadInstance.setLightCoords(light);
		quadInstance.setOverlayCoords(overlay);
		for (BlockStateModelPart part : parts) {
			for (Direction dir : Direction.values()) {
				for (BakedQuad quad : part.getQuads(dir)) {
					consumer.putBakedQuad(pose, quad, quadInstance);
				}
			}
			for (BakedQuad quad : part.getQuads(null)) {
				consumer.putBakedQuad(pose, quad, quadInstance);
			}
		}
	}
}
