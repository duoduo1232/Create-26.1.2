package com.simibubi.create.foundation.model;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelData.Builder;

/**
 * MC 26.1.2 port of Create's model wrapper base class on top of NeoForge's {@link DelegateBlockStateModel}.
 * Bridges MC 26.1.2 {@code collectParts}/{@code particleMaterial} to {@code getModelData}/{@code getQuads}/{@code getParticleIcon}.
 */
public abstract class BakedModelWrapperWithData extends DelegateBlockStateModel {
	protected final BlockStateModel originalModel;

	public BakedModelWrapperWithData(BlockStateModel originalModel) {
		super(originalModel);
		this.originalModel = originalModel;
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		ModelData blockEntityData = level.getModelData(pos);
		ModelData data = getModelData(level, pos, state, blockEntityData != null ? blockEntityData : ModelData.EMPTY);
		Material.Baked particle = resolveParticleMaterial(level, pos, state, data);
		QuadCollection.Builder builder = new QuadCollection.Builder();
		for (Direction side : Direction.values()) {
			for (BakedQuad quad : getQuads(state, side, random, data, null)) {
				builder.addCulledFace(side, quad);
			}
		}
		for (BakedQuad quad : getQuads(state, null, random, data, null)) {
			builder.addUnculledFace(quad);
		}
		parts.add(new SimpleModelWrapper(builder.build(), useAmbientOcclusion(), particle));
	}

	@Override
	public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		ModelData blockEntityData = level.getModelData(pos);
		ModelData data = getModelData(level, pos, state, blockEntityData != null ? blockEntityData : ModelData.EMPTY);
		return resolveParticleMaterial(level, pos, state, data);
	}

	private Material.Baked resolveParticleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state,
		ModelData data) {
		Material.Baked original = originalModel.particleMaterial(level, pos, state);
		TextureAtlasSprite sprite = getParticleIcon(data);
		if (sprite == null || sprite == original.sprite())
			return original;
		return new Material.Baked(sprite, original.forceTranslucent());
	}

	public boolean useAmbientOcclusion() {
		return true;
	}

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
