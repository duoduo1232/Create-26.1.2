package com.simibubi.create.foundation.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3fc;

import com.simibubi.create.foundation.block.render.CustomBlockModels;
import com.simibubi.create.foundation.item.render.CustomItemModels;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;

public class ModelSwapper {

	public interface ItemModelProvider {
		ItemModel wrapItemModel(ItemModel original);
	}

	protected CustomBlockModels customBlockModels = new CustomBlockModels();
	protected CustomItemModels customItemModels = new CustomItemModels();

	public CustomBlockModels getCustomBlockModels() {
		return customBlockModels;
	}

	public CustomItemModels getCustomItemModels() {
		return customItemModels;
	}

	public void onModelBake(ModelEvent.ModifyBakingResult event) {
		Map<BlockState, BlockStateModel> modelRegistry = event.getBakingResult().blockStateModels();
		customBlockModels.forEach((block, modelFunc) -> swapModels(modelRegistry, getAllBlockStateModelLocations(block), modelFunc));

		Map<Identifier, ItemModel> itemModels = event.getBakingResult().itemStackModels();
		BlockStateModel missingBlockModel = event.getBakingResult().missingModels().block();
		customItemModels.forEach((item, modelFunc) -> swapItemModel(modelRegistry, itemModels, item, modelFunc, missingBlockModel));
	}

	public void registerListeners(IEventBus modEventBus) {
		modEventBus.addListener(this::onModelBake);
	}

	public static <T extends BlockStateModel> void swapModels(Map<BlockState, BlockStateModel> modelRegistry,
		List<BlockState> states, Function<BlockStateModel, T> factory) {
		states.forEach(state -> swapModels(modelRegistry, state, factory));
	}

	public static <T extends BlockStateModel> void swapModels(Map<BlockState, BlockStateModel> modelRegistry,
		BlockState state, Function<BlockStateModel, T> factory) {
		BlockStateModel existing = modelRegistry.get(state);
		if (existing != null) {
			modelRegistry.put(state, factory.apply(existing));
		}
	}

	public static <T extends BlockStateModel> void swapItemModel(Map<BlockState, BlockStateModel> blockModels,
		Map<Identifier, ItemModel> itemModels, Item item, Function<BlockStateModel, T> factory,
		BlockStateModel fallbackTemplate) {
		Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
		ItemModel existing = itemModels.get(itemId);
		if (existing == null)
			return;

		BlockStateModel template = fallbackTemplate;
		if (item instanceof BlockItem blockItem) {
			template = blockModels.getOrDefault(blockItem.getBlock().defaultBlockState(), fallbackTemplate);
		}

		BlockStateModel customModel = factory.apply(template);
		if (customModel == null || customModel == template)
			return;

		if (customModel instanceof ItemModelProvider provider) {
			itemModels.put(itemId, provider.wrapItemModel(existing));
		} else if (customModel instanceof ItemModel directItemModel) {
			itemModels.put(itemId, directItemModel);
		} else {
			itemModels.put(itemId, new BlockStateModelItemAdapter(customModel, existing));
		}
	}

	public static List<BlockState> getAllBlockStateModelLocations(Block block) {
		return block.getStateDefinition().getPossibleStates();
	}

	public static List<BakedQuad> collectAllQuads(BlockStateModel model, RandomSource random) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		model.collectParts(random, parts);
		List<BakedQuad> quads = new ArrayList<>();
		for (BlockStateModelPart part : parts) {
			for (Direction dir : Direction.values()) {
				quads.addAll(part.getQuads(dir));
			}
			quads.addAll(part.getQuads(null));
		}
		return quads;
	}

	private static final class BlockStateModelItemAdapter implements ItemModel {
		private final BlockStateModel model;
		private final ItemModel fallback;
		private volatile List<BakedQuad> cachedQuads;
		private volatile Supplier<Vector3fc[]> cachedExtents;

		private BlockStateModelItemAdapter(BlockStateModel model, ItemModel fallback) {
			this.model = model;
			this.fallback = fallback;
		}

		@Override
		public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
			ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			List<BakedQuad> quads = this.cachedQuads;
			if (quads == null) {
				quads = collectAllQuads(model, RandomSource.create(42L));
				this.cachedQuads = quads;
				Vector3fc[] extents = CuboidItemModelWrapper.computeExtents(quads);
				this.cachedExtents = () -> extents;
			}
			if (quads.isEmpty()) {
				fallback.update(output, item, resolver, displayContext, level, owner, seed);
				return;
			}
			output.appendModelIdentityElement(this);
			ItemStackRenderState.LayerRenderState layer = output.newLayer();
			if (item.hasFoil()) {
				layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
				output.setAnimated();
			}
			layer.setUsesBlockLight(true);
			layer.setParticleMaterial(model.particleMaterial());
			layer.setExtents(this.cachedExtents);
			layer.prepareQuadList().addAll(quads);
		}
	}

}
