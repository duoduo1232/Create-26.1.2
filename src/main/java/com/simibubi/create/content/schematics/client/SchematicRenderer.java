package com.simibubi.create.content.schematics.client;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.render.BlockEntityRenderHelper;

import net.createmod.catnip.api.client.animation.AnimationTickHolder;
import net.createmod.catnip.api.level.wrapper.SchematicLevel;
import net.createmod.catnip.api.client.render.ShadedBlockSbbBuilder;
import com.simibubi.create.foundation.render.CreateSuperByteBuffer;
import net.createmod.catnip.api.client.render.SuperRenderTypeBuffer;
import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import net.neoforged.neoforge.model.data.ModelData;

public class SchematicRenderer {

	private static final ThreadLocal<ThreadLocalObjects> THREAD_LOCAL_OBJECTS = ThreadLocal.withInitial(ThreadLocalObjects::new);

	private final Map<RenderType, CreateSuperByteBuffer> bufferCache = new LinkedHashMap<>(getLayerCount());
	private boolean changed;
	protected final SchematicLevel schematic;
	private final BlockPos anchor;
	private final List<BlockEntity> renderedBlockEntities = new ArrayList<>();
	private final BitSet shouldRenderBlockEntities = new BitSet();
	private final BitSet scratchErroredBlockEntities = new BitSet();

	public SchematicRenderer(SchematicLevel world) {
		this.anchor = world.anchor;
		this.schematic = world;
		this.changed = true;

		for (var renderedBlockEntity : schematic.getRenderedBlockEntities()) {
			renderedBlockEntities.add(renderedBlockEntity);
		}
		shouldRenderBlockEntities.set(0, renderedBlockEntities.size());
	}

	public void update() {
		changed = true;
	}

	public void render(PoseStack ms, SuperRenderTypeBuffer buffers) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null)
			return;
		if (changed)
			redraw();
		changed = false;

		bufferCache.forEach((layer, buffer) -> {
			buffer.renderInto(ms, buffers.getBuffer(layer));
		});
		scratchErroredBlockEntities.clear();
		BlockEntityRenderHelper.renderBlockEntities(renderedBlockEntities, shouldRenderBlockEntities, scratchErroredBlockEntities, null, schematic, ms, null, buffers, AnimationTickHolder.getPartialTicks());

		// Don't bother looping over errored BEs again.
		shouldRenderBlockEntities.andNot(scratchErroredBlockEntities);
	}

	protected void redraw() {
		bufferCache.clear();

		for (RenderType layer : List.of(
			net.minecraft.client.renderer.rendertype.RenderTypes.solidMovingBlock(),
			net.minecraft.client.renderer.rendertype.RenderTypes.cutoutMovingBlock(),
			net.minecraft.client.renderer.rendertype.RenderTypes.translucentMovingBlock())) {
			CreateSuperByteBuffer buffer = drawLayer(layer);
			if (!buffer.isEmpty())
				bufferCache.put(layer, buffer);
		}
	}

	protected CreateSuperByteBuffer drawLayer(RenderType layer) {
		ChunkSectionLayer targetLayer = toChunkSectionLayer(layer);
		var modelSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		ModelBlockRenderer renderer = new ModelBlockRenderer(true, true, Minecraft.getInstance().getBlockColors());
		ThreadLocalObjects objects = THREAD_LOCAL_OBJECTS.get();

		RandomSource random = objects.random;
		BlockPos.MutableBlockPos mutableBlockPos = objects.mutableBlockPos;
		SchematicLevel renderWorld = schematic;
		BoundingBox bounds = renderWorld.getBounds();

		ShadedBlockSbbBuilder sbbBuilder = objects.sbbBuilder;
		sbbBuilder.begin();
		if (targetLayer == null)
			return CreateSuperByteBuffer.wrap(sbbBuilder.end());

		net.minecraft.client.renderer.block.BlockAndTintGetter _btg = new net.minecraft.client.renderer.block.BlockAndTintGetter() {
			@Override public net.minecraft.world.level.CardinalLighting cardinalLighting() { return net.minecraft.world.level.CardinalLighting.DEFAULT; }
			@Override public int getBlockTint(BlockPos p, net.minecraft.world.level.ColorResolver r) { return r.getColor(renderWorld.getBiome(p).value(), p.getX(), p.getZ()); }
			@Override public net.minecraft.world.level.lighting.LevelLightEngine getLightEngine() { return renderWorld.getLightEngine(); }
			@Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p) { return renderWorld.getBlockEntity(p); }
			@Override public BlockState getBlockState(BlockPos p) { return renderWorld.getBlockState(p); }
			@Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p) { return renderWorld.getFluidState(p); }
			@Override public int getHeight() { return renderWorld.getHeight(); }
			@Override public int getMinY() { return renderWorld.getMinY(); }
			@Override public ModelData getModelData(BlockPos p) {
				ModelData data = renderWorld.getModelData(p);
				if (data == ModelData.EMPTY) {
					BlockEntity be = renderWorld.getBlockEntity(p);
					if (be != null)
						return be.getModelData();
				}
				return data;
			}
		};
		renderWorld.renderMode = true;
		for (BlockPos localPos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
			BlockPos pos = mutableBlockPos.setWithOffset(localPos, anchor);
			BlockState state = renderWorld.getBlockState(pos);

			if (state.getRenderShape() == RenderShape.MODEL) {
				BlockStateModel model = modelSet.get(state);
				long seed = state.getSeed(pos);
				random.setSeed(seed);
				renderer.tesselateBlock(
					(x, y, z, quad, qi) -> {
						if (quad.materialInfo().layer() == targetLayer) {
							sbbBuilder.putBlockBakedQuad(x + localPos.getX(), y + localPos.getY(), z + localPos.getZ(), quad, qi);
						}
					},
					0, 0, 0, _btg, pos, state, model, seed);
			}
		}
		renderWorld.renderMode = false;

		return CreateSuperByteBuffer.wrap(sbbBuilder.end());
	}

	@Nullable
	private static ChunkSectionLayer toChunkSectionLayer(RenderType layer) {
		if (RenderTypes.solidMovingBlock().equals(layer))
			return ChunkSectionLayer.SOLID;
		if (RenderTypes.cutoutMovingBlock().equals(layer))
			return ChunkSectionLayer.CUTOUT;
		if (RenderTypes.translucentMovingBlock().equals(layer))
			return ChunkSectionLayer.TRANSLUCENT;
		return null;
	}

	private static int getLayerCount() {
		return 3;
	}

	private static class ThreadLocalObjects {
		public final PoseStack poseStack = new PoseStack();
		public final RandomSource random = RandomSource.createThreadSafe();
		public final BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();
		public final ShadedBlockSbbBuilder sbbBuilder = ShadedBlockSbbBuilder.create();
	}

}
