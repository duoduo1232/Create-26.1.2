package com.simibubi.create.foundation.model;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelData.Builder;

/**
 * MC 26.1.2 port of Create's model wrapper base class on top of NeoForge's {@link DelegateBlockStateModel}.
 * Exposes compatibility {@code getQuads}/{@code getParticleIcon} backed by {@code BlockStateModel#collectParts}.
 */
public abstract class BakedModelWrapperWithData extends DelegateBlockStateModel {
	protected final BlockStateModel originalModel;

	public BakedModelWrapperWithData(BlockStateModel originalModel) {
		super(originalModel);
		this.originalModel = originalModel;
	}

	@Override
	public final ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData blockEntityData) {
		Builder builder = ModelData.builder();
		if (originalModel instanceof BakedModelWrapperWithData wrapper)
			wrapper.gatherModelData(builder, world, pos, state, blockEntityData);
		gatherModelData(builder, world, pos, state, blockEntityData);
		return builder.build();
	}

	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType renderType) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		originalModel.collectParts(rand, parts);
		List<BakedQuad> quads = new ArrayList<>();
		for (BlockStateModelPart part : parts) {
			quads.addAll(part.getQuads(side));
		}
		return quads;
	}

	public TextureAtlasSprite getParticleIcon(ModelData data) {
		return originalModel.particleMaterial().sprite();
	}

	protected abstract ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
		BlockPos pos, BlockState state, ModelData blockEntityData);
}
