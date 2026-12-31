package com.simibubi.create.content.equipment.goggles;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3fc;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.model.ModelSwapper;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

public class GogglesModel extends DelegateBlockStateModel implements ModelSwapper.ItemModelProvider {

	public GogglesModel(BlockStateModel template) {
		super(template);
	}

	@Override
	public ItemModel wrapItemModel(ItemModel original) {
		return new GogglesItemModel(original);
	}

	private static final class GogglesItemModel implements ItemModel {
		private final ItemModel original;
		private volatile BlockStateModel cachedPartial;
		private volatile List<BakedQuad> cachedQuads;
		private volatile Supplier<Vector3fc[]> cachedExtents;

		private GogglesItemModel(ItemModel original) {
			this.original = original;
		}

		@Override
		public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
			ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			if (displayContext == ItemDisplayContext.HEAD) {
				BlockStateModel gogglesModel = AllPartialModels.GOGGLES.get();
				if (gogglesModel != null) {
					List<BakedQuad> quads = getCachedQuads(gogglesModel);
					if (!quads.isEmpty()) {
						output.appendModelIdentityElement(this);
						ItemStackRenderState.LayerRenderState layer = output.newLayer();
						if (item.hasFoil()) {
							layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
							output.setAnimated();
						}
						layer.setUsesBlockLight(true);
						layer.setParticleMaterial(gogglesModel.particleMaterial());
						layer.setExtents(this.cachedExtents);
						layer.prepareQuadList().addAll(quads);
						return;
					}
				}
			}
			original.update(output, item, resolver, displayContext, level, owner, seed);
		}

		private List<BakedQuad> getCachedQuads(BlockStateModel gogglesModel) {
			if (this.cachedPartial != gogglesModel || this.cachedQuads == null) {
				List<BakedQuad> quads = ModelSwapper.collectAllQuads(gogglesModel, RandomSource.create(42L));
				Vector3fc[] extents = CuboidItemModelWrapper.computeExtents(quads);
				this.cachedExtents = () -> extents;
				this.cachedQuads = quads;
				this.cachedPartial = gogglesModel;
			}
			return this.cachedQuads;
		}
	}

}
