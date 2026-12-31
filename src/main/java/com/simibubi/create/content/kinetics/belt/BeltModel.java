package com.simibubi.create.content.kinetics.belt;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.foundation.model.BakedQuadHelper;

import net.createmod.catnip.api.client.render.SpriteShiftEntry;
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
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;

public class BeltModel extends DelegateBlockStateModel {

	public static final ModelProperty<CasingType> CASING_PROPERTY = new ModelProperty<>();
	public static final ModelProperty<Boolean> COVER_PROPERTY = new ModelProperty<>();

	private static final SpriteShiftEntry SPRITE_SHIFT = AllSpriteShifts.ANDESIDE_BELT_CASING;

	public BeltModel(BlockStateModel template) {
		super(template);
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		ModelData extraData = level.getModelData(pos);
		if (extraData == null || !extraData.has(CASING_PROPERTY)) {
			delegate.collectParts(level, pos, state, random, parts);
			return;
		}
		CasingType type = extraData.get(CASING_PROPERTY);
		if (type == null || type == CasingType.NONE || type == CasingType.BRASS) {
			delegate.collectParts(level, pos, state, random, parts);
			return;
		}

		QuadCollection.Builder builder = new QuadCollection.Builder();
		for (Direction side : Direction.values()) {
			for (BakedQuad quad : getQuads(state, side, random, extraData, null)) {
				builder.addCulledFace(side, quad);
			}
		}
		for (BakedQuad quad : getQuads(state, null, random, extraData, null)) {
			builder.addUnculledFace(quad);
		}
		parts.add(new SimpleModelWrapper(builder.build(), true, particleMaterial(level, pos, state)));
	}

	@Override
	public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		ModelData data = level.getModelData(pos);
		Material.Baked original = delegate.particleMaterial(level, pos, state);
		TextureAtlasSprite sprite = getParticleIcon(data != null ? data : ModelData.EMPTY);
		if (sprite == null || sprite == original.sprite())
			return original;
		return new Material.Baked(sprite, original.forceTranslucent());
	}

	public TextureAtlasSprite getParticleIcon(ModelData data) {
		if (!data.has(CASING_PROPERTY))
			return delegate.particleMaterial().sprite();
		CasingType type = data.get(CASING_PROPERTY);
		if (type == CasingType.NONE || type == CasingType.BRASS)
			return delegate.particleMaterial().sprite();
		return AllSpriteShifts.ANDESITE_CASING.getOriginal();
	}

	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData extraData, RenderType renderType) {
		// Remove deprecated super.getQuads / getParticleIcon calls on DelegateBlockStateModel
		List<BlockStateModelPart> _parts = new ArrayList<>();
		delegate.collectParts(rand, _parts);
		List<BakedQuad> quads = new ArrayList<>();
		for (BlockStateModelPart _p : _parts) {
			quads.addAll(_p.getQuads(side));
		}

		CasingType type = extraData.get(CASING_PROPERTY);
		if (type == null || type == CasingType.NONE || type == CasingType.BRASS)
			return quads;

		for (int i = 0; i < quads.size(); i++) {
			BakedQuad quad = quads.get(i);
			TextureAtlasSprite original = quad.materialInfo().sprite();
			if (original != SPRITE_SHIFT.getOriginal())
				continue;

			int[] vertexData = BakedQuadHelper.toVertices(quad);

			for (int vertex = 0; vertex < 4; vertex++) {
				float u = BakedQuadHelper.getU(vertexData, vertex);
				float v = BakedQuadHelper.getV(vertexData, vertex);
				BakedQuadHelper.setU(vertexData, vertex, SPRITE_SHIFT.getTargetU(u));
				BakedQuadHelper.setV(vertexData, vertex, SPRITE_SHIFT.getTargetV(v));
			}

			quads.set(i, BakedQuadHelper.cloneWithCustomGeometry(quad, vertexData, SPRITE_SHIFT.getTarget()));
		}

		return quads;
	}

}
