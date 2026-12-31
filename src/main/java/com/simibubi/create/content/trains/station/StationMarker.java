package com.simibubi.create.content.trains.station;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllMapDecorationTypes;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.createmod.catnip.api.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class StationMarker {
	public static final Codec<StationMarker> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BlockPos.CODEC.fieldOf("source").forGetter(StationMarker::getSource),
		BlockPos.CODEC.fieldOf("target").forGetter(StationMarker::getTarget),
		ComponentSerialization.CODEC.optionalFieldOf("name", CommonComponents.EMPTY).forGetter(StationMarker::getName)
	).apply(instance, StationMarker::new));

	private final BlockPos source;
	private final BlockPos target;
	private final Component name;
	private final String id;

	public StationMarker(BlockPos source, BlockPos target, Component name) {
		this.source = source;
		this.target = target;
		this.name = name;
		id = "create:station-" + target.getX() + "," + target.getY() + "," + target.getZ();
	}

	public static StationMarker load(CompoundTag tag, HolderLookup.Provider registries) {
		BlockPos source = NBTHelper.readBlockPos(tag, "source");
		BlockPos target = NBTHelper.readBlockPos(tag, "target");
		Component name = com.simibubi.create.foundation.utility.CreateComponentSerializer.fromJson(tag.getStringOr("name", ""), registries);
		if (name == null) name = CommonComponents.EMPTY;

		return new StationMarker(source, target, name);
	}

	public static StationMarker fromWorld(BlockGetter level, BlockPos pos) {
		Optional<StationBlockEntity> stationOption = AllBlockEntityTypes.TRACK_STATION.get(level, pos);

		if (stationOption.isEmpty() || stationOption.get().getStation() == null)
			return null;

		String name = stationOption.get()
			.getStation().name;
		return new StationMarker(pos, BlockEntityBehaviour.get(stationOption.get(), TrackTargetingBehaviour.TYPE)
			.getPositionForMapMarker(), Component.literal(name));
	}

	public CompoundTag save(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.put("source", com.simibubi.create.foundation.utility.CreateNbtHelper.writeBlockPos(source));
		tag.put("target", com.simibubi.create.foundation.utility.CreateNbtHelper.writeBlockPos(target));
		tag.putString("name", com.simibubi.create.foundation.utility.CreateComponentSerializer.toJson(name, registries));

		return tag;
	}

	public BlockPos getSource() {
		return source;
	}

	public BlockPos getTarget() {
		return target;
	}

	public Component getName() {
		return name;
	}

	public String getId() {
		return id;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		StationMarker that = (StationMarker) o;

		if (!target.equals(that.target)) return false;
		return name.equals(that.name);
	}

	@Override
	public int hashCode() {
		return Objects.hash(target, name);
	}

	public static MapDecoration createStationDecoration(byte x, byte y, Optional<Component> name) {
		return new MapDecoration(AllMapDecorationTypes.STATION_MAP_DECORATION, x, y, (byte) 0, name);
	}

	public static Codec<MapItemSavedData> wrapMapDataCodec(Codec<MapItemSavedData> baseCodec, String key) {
		Codec<List<StationMarker>> listCodec = CODEC.listOf();
		MapCodec<List<StationMarker>> fieldCodec = listCodec.optionalFieldOf(key, List.of());

		return new Codec<>() {
			@Override
			public <T> DataResult<Pair<MapItemSavedData, T>> decode(DynamicOps<T> ops, T input) {
				return baseCodec.decode(ops, input).flatMap(pair -> {
					MapItemSavedData data = pair.getFirst();
					return ops.getMap(input)
						.flatMap(map -> fieldCodec.decode(ops, map))
						.map(markers -> {
							if (data instanceof StationMapData stationMapData) {
								for (StationMarker marker : markers) {
									stationMapData.addStationMarker(marker);
								}
							}
							return pair;
						});
				});
			}

			@Override
			public <T> DataResult<T> encode(MapItemSavedData input, DynamicOps<T> ops, T prefix) {
				DataResult<T> baseEncoded = baseCodec.encode(input, ops, prefix);
				if (!(input instanceof StationMapData stationMapData))
					return baseEncoded;

				Collection<StationMarker> markers = stationMapData.getStationMarkers();
				if (markers.isEmpty())
					return baseEncoded;

				return baseEncoded.flatMap(encoded ->
					listCodec.encodeStart(ops, List.copyOf(markers))
						.flatMap(encodedMarkers -> ops.mergeToMap(encoded, ops.createString(key), encodedMarkers))
				);
			}
		};
	}
}
