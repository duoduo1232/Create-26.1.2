package com.simibubi.create.content.trains.track;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.model.BakedQuadHelper;

import net.createmod.catnip.api.math.VecHelper;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;

public class TrackModel extends DelegateBlockStateModel {

	public TrackModel(BlockStateModel originalModel) {
		super(originalModel);
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		ModelData extraData = level.getModelData(pos);
		if (extraData == null || !extraData.has(TrackBlockEntityTilt.ASCENDING_PROPERTY)) {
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
		return delegate.particleMaterial(level, pos, state);
	}

	public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
											 @NotNull RandomSource rand, @NotNull ModelData extraData, @Nullable RenderType renderType) {
		List<BlockStateModelPart> _parts = new ArrayList<>();
		delegate.collectParts(rand, _parts);
		List<BakedQuad> templateQuads = new ArrayList<>();
		for (BlockStateModelPart _p : _parts) templateQuads.addAll(_p.getQuads(side));
		if (templateQuads.isEmpty())
			return templateQuads;
		if (!extraData.has(TrackBlockEntityTilt.ASCENDING_PROPERTY))
			return templateQuads;

		double angleIn = extraData.get(TrackBlockEntityTilt.ASCENDING_PROPERTY);
		double angle = Math.abs(angleIn);
		boolean flip = angleIn < 0;

		TrackShape trackShape = state.getValue(TrackBlock.SHAPE);
		double hAngle = switch (trackShape) {
			case XO -> 0;
			case PD -> 45;
			case ZO -> 90;
			case ND -> 135;
			default -> 0;
		};

		Vec3 verticalOffset = new Vec3(0, -0.25, 0);
		Vec3 diagonalRotationPoint =
			(trackShape == TrackShape.ND || trackShape == TrackShape.PD) ? new Vec3((Mth.SQRT_OF_TWO - 1) / 2, 0, 0)
				: Vec3.ZERO;

		UnaryOperator<Vec3> transform = v -> {
			v = v.add(verticalOffset);
			v = VecHelper.rotateCentered(v, hAngle, Axis.Y);
			v = v.add(diagonalRotationPoint);
			v = VecHelper.rotate(v, angle, Axis.Z);
			v = v.subtract(diagonalRotationPoint);
			v = VecHelper.rotateCentered(v, -hAngle + (flip ? 180 : 0), Axis.Y);
			v = v.subtract(verticalOffset);
			return v;
		};

		List<BakedQuad> quads = new ArrayList<>(templateQuads.size());
		for (BakedQuad templateQuad : templateQuads) {
			int[] vertexData = BakedQuadHelper.toVertices(templateQuad);
			for (int j = 0; j < 4; j++)
				BakedQuadHelper.setXYZ(vertexData, j, transform.apply(BakedQuadHelper.getXYZ(vertexData, j)));
			quads.add(BakedQuadHelper.cloneWithCustomGeometry(templateQuad, vertexData));
		}

		return quads;
	}

}
