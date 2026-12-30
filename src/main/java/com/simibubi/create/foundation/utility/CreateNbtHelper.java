package com.simibubi.create.foundation.utility;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Local 26.1.2 NBT helper restoring Catnip 1.x / MC 1.21.1 convenience methods.
 */
public final class CreateNbtHelper {
	private CreateNbtHelper() {}

	public static <T extends Enum<?>> void writeEnum(CompoundTag nbt, String key, T enumConstant) {
		nbt.putString(key, enumConstant.name());
	}

	public static <T extends Enum<T>> T readEnum(CompoundTag nbt, String key, Class<T> enumClass) {
		String name = nbt.getStringOr(key, "");
		T[] constants = enumClass.getEnumConstants();
		for (T constant : constants) {
			if (constant.name().equalsIgnoreCase(name)) {
				return constant;
			}
		}
		return constants[0];
	}

	public static void putUUID(CompoundTag nbt, String key, UUID uuid) {
		nbt.store(key, UUIDUtil.CODEC, uuid);
	}

	@Nullable
	public static UUID getUUID(CompoundTag nbt, String key) {
		return nbt.read(key, UUIDUtil.CODEC).orElse(null);
	}

	public static boolean hasUUID(CompoundTag nbt, String key) {
		return nbt.read(key, UUIDUtil.CODEC).isPresent();
	}

	public static Tag writeBlockPos(BlockPos pos) {
		return new IntArrayTag(new int[] { pos.getX(), pos.getY(), pos.getZ() });
	}

	public static CompoundTag saveOptional(ItemStack stack, HolderLookup.Provider registries) {
		if (stack.isEmpty()) {
			return new CompoundTag();
		}
		Tag encoded = ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack)
			.result()
			.orElseGet(CompoundTag::new);
		return encoded instanceof CompoundTag ct ? ct : new CompoundTag();
	}

	public static ItemStack getCraftingRemainder(ItemStack stack) {
		ItemStackTemplate rem = stack.getItem().getCraftingRemainder();
		return rem != null ? rem.create() : ItemStack.EMPTY;
	}

	public static boolean hasCraftingRemainder(ItemStack stack) {
		return stack.getItem().getCraftingRemainder() != null;
	}

	public static ListTag writeItemList(Iterable<ItemStack> stacks, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				list.add(saveOptional(stack, registries));
			}
		}
		return list;
	}

	public static NonNullList<ItemStack> readItemList(ListTag list, HolderLookup.Provider registries) {
		NonNullList<ItemStack> out = NonNullList.create();
		for (int i = 0; i < list.size(); i++) {
			out.add(parseOptional(registries, list.getCompoundOrEmpty(i)));
		}
		return out;
	}

	public static void writeIdentifier(CompoundTag nbt, String key, Identifier id) {
		nbt.putString(key, id.toString());
	}

	@Nullable
	public static Identifier readIdentifier(CompoundTag nbt, String key) {
		String s = nbt.getStringOr(key, "");
		return s.isEmpty() ? null : Identifier.tryParse(s);
	}

	public static ItemStack parseOptional(HolderLookup.Provider registries, CompoundTag tag) {
		if (tag.isEmpty()) {
			return ItemStack.EMPTY;
		}
		return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
			.result()
			.orElse(ItemStack.EMPTY);
	}

	public static Tag createUUID(UUID uuid) {
		return UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, uuid)
			.result()
			.orElseGet(() -> new IntArrayTag(new int[4]));
	}

	public static UUID loadUUID(Tag tag) {
		return UUIDUtil.CODEC.parse(NbtOps.INSTANCE, tag)
			.result()
			.orElseThrow(() -> new IllegalArgumentException("Invalid UUID tag: " + tag));
	}

	public static FluidStack parseOptionalFluid(HolderLookup.Provider registries, CompoundTag tag) {
		if (tag.isEmpty()) {
			return FluidStack.EMPTY;
		}
		return FluidStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
			.result()
			.orElse(FluidStack.EMPTY);
	}

	public static CompoundTag saveOptionalFluid(FluidStack stack, HolderLookup.Provider registries) {
		if (stack.isEmpty()) {
			return new CompoundTag();
		}
		Tag encoded = FluidStack.OPTIONAL_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack)
			.result()
			.orElseGet(CompoundTag::new);
		return encoded instanceof CompoundTag ct ? ct : new CompoundTag();
	}
}
