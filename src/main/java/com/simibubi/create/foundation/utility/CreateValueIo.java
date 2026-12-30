package com.simibubi.create.foundation.utility;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * Local MC 26.1.2 bridge converting between {@link CompoundTag} and {@link ValueInput}/{@link ValueOutput}
 * for {@link ValueIOSerializable} objects such as {@code ItemStackHandler}.
 */
public final class CreateValueIo {
	private CreateValueIo() {}

	public static TagValueOutput createOutput(HolderLookup.Provider registries) {
		return TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
	}

	public static ValueInput createInput(HolderLookup.Provider registries, CompoundTag tag) {
		return TagValueInput.create(ProblemReporter.DISCARDING, registries, tag);
	}

	public static CompoundTag serialize(ValueIOSerializable obj, HolderLookup.Provider registries) {
		TagValueOutput out = createOutput(registries);
		obj.serialize(out);
		return out.buildResult();
	}

	public static void deserialize(ValueIOSerializable obj, HolderLookup.Provider registries, CompoundTag tag) {
		obj.deserialize(createInput(registries, tag));
	}

	public static ValueOutput outputOf(HolderLookup.Provider registries) {
		return createOutput(registries);
	}

	public static CompoundTag writeLerped(net.createmod.catnip.api.animation.LerpedFloat f, HolderLookup.Provider registries) {
		TagValueOutput out = createOutput(registries);
		f.write(out);
		return out.buildResult();
	}

	public static void readLerped(net.createmod.catnip.api.animation.LerpedFloat f, CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		f.read(createInput(registries, tag), clientPacket);
	}

	public static net.minecraft.nbt.ListTag saveInventory(net.minecraft.world.entity.player.Inventory inv, HolderLookup.Provider registries) {
		TagValueOutput out = createOutput(registries);
		inv.save(out.list("Items", net.minecraft.world.ItemStackWithSlot.CODEC));
		return out.buildResult().getListOrEmpty("Items");
	}

	public static void loadInventory(net.minecraft.world.entity.player.Inventory inv, net.minecraft.nbt.ListTag list, HolderLookup.Provider registries) {
		CompoundTag wrapper = new CompoundTag();
		wrapper.put("Items", list);
		inv.load(createInput(registries, wrapper).listOrEmpty("Items", net.minecraft.world.ItemStackWithSlot.CODEC));
	}
}
