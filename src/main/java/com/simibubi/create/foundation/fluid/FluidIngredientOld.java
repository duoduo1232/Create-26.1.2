package com.simibubi.create.foundation.fluid;

import java.util.Optional;

import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.fluids.crafting.DataComponentFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

@ScheduledForRemoval(inVersion = "1.21.1+ Port")
@Deprecated(since = "6.0.7", forRemoval = true)
public class FluidIngredientOld {
	private static final Encoder<SizedFluidIngredient> UNSUPPORTED_ENCODER = Encoder.error(
		"Legacy FluidIngredientOld format is decode-only and cannot be encoded; use SizedFluidIngredient.CODEC instead");

	private static final Codec<HolderSet<Fluid>> SAFE_FLUID_TAG_SET = new Codec<>() {
		@Override
		public <T> DataResult<Pair<HolderSet<Fluid>, T>> decode(DynamicOps<T> ops, T input) {
			return TagKey.codec(Registries.FLUID).decode(ops, input).flatMap(pair -> {
				TagKey<Fluid> tag = pair.getFirst();
				Optional<HolderSet.Named<Fluid>> resolved = Optional.empty();
				if (ops instanceof RegistryOps<T> registryOps) {
					resolved = registryOps.getter(Registries.FLUID).flatMap(getter -> getter.get(tag));
				}
				if (resolved.isEmpty()) {
					resolved = BuiltInRegistries.FLUID.get(tag);
				}
				return resolved
					.<DataResult<Pair<HolderSet<Fluid>, T>>>map(holders -> DataResult.success(Pair.of(holders, pair.getSecond())))
					.orElseGet(() -> DataResult.error(() -> "Unknown fluid tag: " + tag.location()));
			});
		}

		@Override
		public <T> DataResult<T> encode(HolderSet<Fluid> input, DynamicOps<T> ops, T prefix) {
			return DataResult.error(() -> "Legacy FluidIngredientOld format is decode-only and cannot be encoded");
		}
	};

	private static final Codec<SizedFluidIngredient> FLUID_STACK = RecordCodecBuilder.create(i -> i.group(
			validatedType("fluid_stack"),
			BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(s -> {
				throw new UnsupportedOperationException("Legacy FluidIngredientOld format is decode-only");
			}),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(s -> DataComponentPatch.EMPTY),
			ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(SizedFluidIngredient::amount)
		).apply(i, (type, fluid, components, amount) -> {
			FluidIngredient ingredient = components.isEmpty()
				? FluidIngredient.of(fluid)
				: DataComponentFluidIngredient.of(false, components.split().added(), fluid);
			return new SizedFluidIngredient(ingredient, amount);
		})
	);

	private static final Codec<SizedFluidIngredient> FLUID_TAG = RecordCodecBuilder.create(i -> i.group(
		validatedType("fluid_tag"),
		SAFE_FLUID_TAG_SET.fieldOf("fluid_tag").forGetter(s -> {
			throw new UnsupportedOperationException("Legacy FluidIngredientOld format is decode-only");
		}),
		ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(SizedFluidIngredient::amount)
	).apply(i, (type, fluidSet, amount) -> new SizedFluidIngredient(FluidIngredient.of(fluidSet), amount)));

	public static final Codec<SizedFluidIngredient> CODEC = Codec.of(
		UNSUPPORTED_ENCODER,
		Codec.withAlternative(FLUID_STACK, FLUID_TAG)
	);

	private static <T> RecordCodecBuilder<T, String> validatedType(String requiredType) {
		return Codec.STRING
			.validate(s -> s.equals(requiredType) ? DataResult.success(s) : DataResult.error(() -> "Invalid Type: " + s))
			.fieldOf("type")
			.forGetter(s -> requiredType);
	}
}
