package com.simibubi.create.foundation.utility;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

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

	public static Tag saveOptional(ItemStack stack, HolderLookup.Provider registries) {
		if (stack.isEmpty()) {
			return new CompoundTag();
		}
		return ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack)
			.result()
			.orElseGet(CompoundTag::new);
	}

	public static ItemStack parseOptional(HolderLookup.Provider registries, CompoundTag tag) {
		if (tag.isEmpty()) {
			return ItemStack.EMPTY;
		}
		return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
			.result()
			.orElse(ItemStack.EMPTY);
	}
}
