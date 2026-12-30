package com.simibubi.create.foundation.model;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.simibubi.create.foundation.block.render.CustomBlockModels;
import com.simibubi.create.foundation.item.render.CustomItemModels;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;

public class ModelSwapper {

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

	public static List<BlockState> getAllBlockStateModelLocations(Block block) {
		return block.getStateDefinition().getPossibleStates();
	}

}
