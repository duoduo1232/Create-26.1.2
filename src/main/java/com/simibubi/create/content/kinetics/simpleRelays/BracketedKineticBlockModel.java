package com.simibubi.create.content.kinetics.simpleRelays;

import java.util.Collections;
import java.util.List;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

// VirtualRenderHelper removed in Ponder 26.1.2
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;

public class BracketedKineticBlockModel extends DelegateBlockStateModel {

	private static final ModelProperty<BracketedModelData> BRACKET_PROPERTY = new ModelProperty<>();

	public BracketedKineticBlockModel(BlockStateModel template) {
		super(template);
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		ModelData blockEntityData = level.getModelData(pos);
		ModelData data = getModelData(level, pos, state, blockEntityData != null ? blockEntityData : ModelData.EMPTY);
		if (data.has(BRACKET_PROPERTY)) {
			BracketedModelData pipeData = data.get(BRACKET_PROPERTY);
			if (pipeData != null && pipeData.getBracket() != null) {
				pipeData.getBracket().collectParts(level, pos, state, random, parts);
				return;
			}
		}
		delegate.collectParts(level, pos, state, random, parts);
	}

	@Override
	public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		return delegate.particleMaterial(level, pos, state);
	}

	public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData blockEntityData) {
		BracketedModelData data = new BracketedModelData();
		BracketedBlockEntityBehaviour attachmentBehaviour =
			BlockEntityBehaviour.get(world, pos, BracketedBlockEntityBehaviour.TYPE);
		if (attachmentBehaviour != null)
			data.putBracket(attachmentBehaviour.getBracket());
		return ModelData.builder().with(BRACKET_PROPERTY, data)
			.build();
	}

	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType renderType) {
		if (data.has(BRACKET_PROPERTY)) {
			BracketedModelData pipeData = data.get(BRACKET_PROPERTY);
			BlockStateModel bracket = pipeData.getBracket();
			if (bracket != null)
				return com.simibubi.create.foundation.render.CreateItemRenderCompat.getQuads(bracket, side, rand);
		}
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> _parts = new java.util.ArrayList<>();
		delegate.collectParts(rand, _parts);
		List<BakedQuad> _quads = new java.util.ArrayList<>();
		for (net.minecraft.client.renderer.block.dispatch.BlockStateModelPart _p : _parts) _quads.addAll(_p.getQuads(side));
		return _quads;
	}

	private static class BracketedModelData {
		private BlockStateModel bracket;

		public void putBracket(BlockState state) {
			if (state != null) {
				this.bracket = Minecraft.getInstance()
					.getModelManager().getBlockStateModelSet().get(state);
			}
		}

		public BlockStateModel getBracket() {
			return bracket;
		}
	}

}
