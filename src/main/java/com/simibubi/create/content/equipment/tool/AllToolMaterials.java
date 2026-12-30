package com.simibubi.create.content.equipment.tool;

import com.simibubi.create.Create;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class AllToolMaterials {
	private static final TagKey<Item> CARDBOARD_REPAIR = TagKey.create(Registries.ITEM, Create.asResource("cardboard"));

	public static final ToolMaterial CARDBOARD = new ToolMaterial(
		BlockTags.INCORRECT_FOR_WOODEN_TOOL,
		1,
		1.0F,
		2.0F,
		1,
		CARDBOARD_REPAIR
	);

	private AllToolMaterials() {}
}
