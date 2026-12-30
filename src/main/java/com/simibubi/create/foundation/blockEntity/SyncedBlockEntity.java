package com.simibubi.create.foundation.blockEntity;

import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@ParametersAreNonnullByDefault
public abstract class SyncedBlockEntity extends BlockEntity {
	private static final String CREATE_DATA_KEY = "CreateData";
	private static final MapCodec<CompoundTag> ROOT_TAG_CODEC = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);
	private static final Set<String> RESERVED_KEYS = Set.of(
		"id", "x", "y", "z", "components", "keepPacked", "NeoForgeData", "neoforge:attachments"
	);

	public SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	private static CompoundTag readRootTag(ValueInput input) {
		CompoundTag root = input.read(ROOT_TAG_CODEC).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		if (root.contains(CREATE_DATA_KEY)) {
			CompoundTag legacy = root.getCompoundOrEmpty(CREATE_DATA_KEY);
			root.remove(CREATE_DATA_KEY);
			if (!legacy.isEmpty()) {
				CompoundTag merged = legacy.copy();
				merged.merge(root);
				return merged;
			}
		}
		return root;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return writeClient(new CompoundTag(), registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		loadAdditional(readRootTag(input), input.lookup());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		CompoundTag tag = new CompoundTag();
		saveAdditional(tag, level != null ? level.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
		for (String reservedKey : RESERVED_KEYS) {
			tag.remove(reservedKey);
		}
		if (!tag.isEmpty()) {
			output.store(ROOT_TAG_CODEC, tag);
		}
	}

	@Override
	public void handleUpdateTag(ValueInput input) {
		readClient(readRootTag(input), input.lookup());
	}

	@Override
	public void onDataPacket(Connection net, ValueInput input) {
		readClient(readRootTag(input), input.lookup());
	}

	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
	}

	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
	}

	// Special handling for client update packets
	public void readClient(CompoundTag tag, HolderLookup.Provider registries) {
		loadAdditional(tag, registries);
	}

	// Special handling for client update packets
	public CompoundTag writeClient(CompoundTag tag, HolderLookup.Provider registries) {
		saveAdditional(tag, registries);
		return tag;
	}

	public void sendData() {
		if (level instanceof ServerLevel serverLevel)
			serverLevel.getChunkSource().blockChanged(getBlockPos());
	}

	public void notifyUpdate() {
		setChanged();
		sendData();
	}

	public HolderGetter<Block> blockHolderGetter() {
		return level != null ? level.holderLookup(Registries.BLOCK) : BuiltInRegistries.BLOCK;
	}
}
