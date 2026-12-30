package com.simibubi.create.foundation.render;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

/**
 * Local 26.1.2 adapter wrapping any {@link Level} / {@link BlockAndLightGetter}
 * as a {@link BlockAndTintGetter} for Catnip's {@code useLevelLight}.
 */
public final class CreateBlockAndTintGetter implements BlockAndTintGetter {
	private final BlockAndLightGetter delegate;

	private CreateBlockAndTintGetter(BlockAndLightGetter delegate) {
		this.delegate = delegate;
	}

	public static BlockAndTintGetter wrap(BlockAndLightGetter level) {
		return level instanceof BlockAndTintGetter batg ? batg : new CreateBlockAndTintGetter(level);
	}

	@Override
	public CardinalLighting cardinalLighting() {
		return CardinalLighting.DEFAULT;
	}

	@Override
	public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
		return 0xFFFFFF;
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return delegate.getLightEngine();
	}

	@Override
	@Nullable
	public BlockEntity getBlockEntity(BlockPos pos) {
		return delegate.getBlockEntity(pos);
	}

	@Override
	public BlockState getBlockState(BlockPos pos) {
		return delegate.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(BlockPos pos) {
		return delegate.getFluidState(pos);
	}

	@Override
	public int getHeight() {
		return delegate.getHeight();
	}

	@Override
	public int getMinY() {
		return delegate.getMinY();
	}
}
