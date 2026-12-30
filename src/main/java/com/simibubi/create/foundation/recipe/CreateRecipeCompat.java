package com.simibubi.create.foundation.recipe;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

/**
 * Unified MC 26.1.2 recipe access backed by {@link ServerLevel#recipeAccess()} on the server
 * and {@link RecipesReceivedEvent} {@link RecipeMap} on the client.
 */
public final class CreateRecipeCompat {
	private static volatile RecipeMap clientRecipes = RecipeMap.EMPTY;

	private CreateRecipeCompat() {}

	public static RecipeMap getRecipeMap(@Nullable Level level) {
		if (level instanceof ServerLevel serverLevel) {
			return serverLevel.recipeAccess().recipeMap();
		}
		return clientRecipes;
	}

	public static Collection<RecipeHolder<?>> getRecipes(@Nullable Level level) {
		return getRecipeMap(level).values();
	}

	public static <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getAllRecipesFor(
		@Nullable Level level, RecipeType<T> type) {
		return getRecipeMap(level).byType(type);
	}

	public static <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getRecipeFor(
		@Nullable Level level, RecipeType<T> type, I input) {
		return getRecipeMap(level).getRecipesFor(type, input, level).findFirst();
	}

	public static <I extends RecipeInput, T extends Recipe<I>> List<RecipeHolder<T>> getRecipesFor(
		@Nullable Level level, RecipeType<T> type, I input) {
		return getRecipeMap(level).getRecipesFor(type, input, level).toList();
	}

	public static <I extends RecipeInput, T extends Recipe<I>> NonNullList<ItemStack> getRemainingItemsFor(
		@Nullable Level level, RecipeType<T> type, I input) {
		Optional<RecipeHolder<T>> holder = getRecipeFor(level, type, input);
		if (holder.isPresent()) {
			net.minecraft.world.item.crafting.Recipe<I> recipe = holder.get().value();
			if (recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe cr) {
				return cr.getRemainingItems((net.minecraft.world.item.crafting.CraftingInput) input);
			}
		}
		NonNullList<ItemStack> list = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for (int i = 0; i < list.size(); i++) {
			net.minecraft.world.item.ItemStackTemplate rem = input.getItem(i).getItem().getCraftingRemainder();
			if (rem != null) list.set(i, rem.create());
		}
		return list;
	}

	public static Optional<RecipeHolder<?>> byKey(@Nullable Level level, ResourceKey<Recipe<?>> key) {
		return Optional.ofNullable(getRecipeMap(level).byKey(key));
	}

	public static Optional<RecipeHolder<?>> byKey(@Nullable Level level, Identifier id) {
		return byKey(level, ResourceKey.create(Registries.RECIPE, id));
	}

	public static NonNullList<Ingredient> getIngredients(Recipe<?> recipe) {
		return NonNullList.copyOf(recipe.placementInfo().ingredients());
	}

	public static ItemStack[] getItems(Ingredient ingredient) {
		return ingredient.items().map(h -> new ItemStack(h.value())).toArray(ItemStack[]::new);
	}

	public static ItemStack getResultItem(Recipe<?> recipe, @Nullable HolderLookup.Provider registries) {
		if (recipe instanceof com.simibubi.create.content.processing.recipe.ProcessingRecipe<?, ?> pr) {
			if (!pr.getRollableResults().isEmpty()) {
				return pr.getRollableResults().get(0).getStack();
			}
			return ItemStack.EMPTY;
		}
		if (recipe instanceof ShapelessRecipe sr) {
			return sr.result().create();
		}
		for (RecipeDisplay display : recipe.display()) {
			SlotDisplay result = display.result();
			if (result instanceof SlotDisplay.ItemStackSlotDisplay isd) {
				return isd.stack().create();
			}
			if (result instanceof SlotDisplay.ItemSlotDisplay id) {
				return new ItemStack(id.item().value());
			}
		}
		return ItemStack.EMPTY;
	}

	public static void setClientRecipes(RecipeMap map) {
		clientRecipes = map != null ? map : RecipeMap.EMPTY;
	}

	@EventBusSubscriber(Dist.CLIENT)
	public static final class ClientEvents {
		private ClientEvents() {}

		@SubscribeEvent
		public static void onRecipesReceived(RecipesReceivedEvent event) {
			setClientRecipes(event.getRecipeMap());
		}

		@SubscribeEvent
		public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
			setClientRecipes(RecipeMap.EMPTY);
		}
	}
}
