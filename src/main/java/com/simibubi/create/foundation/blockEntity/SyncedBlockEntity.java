package com.simibubi.create.foundation.blockEntity;

import javax.annotation.ParametersAreNonnullByDefault;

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

	public SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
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
		CompoundTag tag = input.read(CREATE_DATA_KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
		loadAdditional(tag, input.lookup());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		CompoundTag tag = new CompoundTag();
		saveAdditional(tag, level != null ? level.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
		if (!tag.isEmpty()) {
			output.store(CREATE_DATA_KEY, CompoundTag.CODEC, tag);
		}
	}

	@Override
	public void handleUpdateTag(ValueInput input) {
		CompoundTag tag = input.read(CREATE_DATA_KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
		readClient(tag, input.lookup());
	}

	@Override
	public void onDataPacket(Connection net, ValueInput input) {
		CompoundTag tag = input.read(CREATE_DATA_KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
		readClient(tag, input.lookup());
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
		return level != null ? level.holderLookup(Registries.BLOCK) : BuiltInRegistries.BLOCK.asLookup();
	}
}
