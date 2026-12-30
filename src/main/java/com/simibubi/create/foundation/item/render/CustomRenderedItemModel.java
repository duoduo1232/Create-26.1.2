package com.simibubi.create.foundation.item.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

public class CustomRenderedItemModel extends DelegateBlockStateModel {

	public CustomRenderedItemModel(BlockStateModel originalModel) {
		super(originalModel);
	}

	public BlockStateModel getOriginalModel() {
		return delegate;
	}

}
