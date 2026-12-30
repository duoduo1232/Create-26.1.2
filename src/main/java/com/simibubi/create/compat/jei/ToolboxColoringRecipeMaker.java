package com.simibubi.create.compat.jei;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;

import java.util.Arrays;
import java.util.stream.Stream;

public final class ToolboxColoringRecipeMaker {

	// From JEI's ShulkerBoxColoringRecipeMaker
	public static Stream<RecipeHolder<CraftingRecipe>> createRecipes() {
		String group = "create.toolbox.color";
		ItemStack baseShulkerStack = AllBlocks.TOOLBOXES.get(DyeColor.BROWN)
			.asStack();
		Ingredient baseShulkerIngredient = Ingredient.of((baseShulkerStack).getItem());

		return Arrays.stream(DyeColor.values())
			.filter(dc -> dc != DyeColor.BROWN)
			.map(color -> {
				Item dye = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
					net.minecraft.resources.Identifier.withDefaultNamespace(color.getName() + "_dye"));
				Ingredient colorIngredient = Ingredient.of(dye);
				java.util.List<Ingredient> inputs = java.util.List.of(baseShulkerIngredient, colorIngredient);
				Block coloredShulkerBox = AllBlocks.TOOLBOXES.get(color)
					.get();
				net.minecraft.world.item.ItemStackTemplate output = new net.minecraft.world.item.ItemStackTemplate(coloredShulkerBox.asItem());
				ShapelessRecipe recipe = new ShapelessRecipe(
					new net.minecraft.world.item.crafting.Recipe.CommonInfo(true),
					new net.minecraft.world.item.crafting.CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, group),
					output, inputs);
				return new RecipeHolder<>(
					net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, Create.asResource(group + "/" + color.getName())),
					recipe);
			});
	}

	private ToolboxColoringRecipeMaker() {}

}
