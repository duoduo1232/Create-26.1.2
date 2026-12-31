package net.createmod.catnip.net.base;

import java.util.ArrayList;
import java.util.List;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Local 26.1.2 compatibility layer replacing Catnip 1.x CatnipPacketRegistry.
 */
public class CatnipPacketRegistry {
	private static final List<CatnipPacketRegistry> REGISTRIES = new ArrayList<>();

	private final String modId;
	private final String version;
	private final List<PacketType<?>> packets = new ArrayList<>();

	public CatnipPacketRegistry(String modId, String version) {
		this.modId = modId;
		this.version = version;
	}

	public <T extends BasePacketPayload> void registerPacket(PacketType<T> packetType) {
		packets.add(packetType);
	}

	public void registerAllPackets() {
		REGISTRIES.add(this);
	}

	public static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
		for (CatnipPacketRegistry registry : REGISTRIES) {
			PayloadRegistrar registrar = event.registrar(registry.modId).versioned(registry.version);
			for (PacketType<?> packet : registry.packets) {
				registerOne(registrar, packet);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static <T extends BasePacketPayload> void registerOne(PayloadRegistrar registrar, PacketType<T> packet) {
		if (ServerboundPacketPayload.class.isAssignableFrom(packet.clazz())) {
			registrar.playToServer(packet.type(), (StreamCodec<? super RegistryFriendlyByteBuf, T>) packet.codec(), (payload, ctx) -> {
				if (ctx.player() instanceof ServerPlayer sp && payload instanceof ServerboundPacketPayload sb) {
					ctx.enqueueWork(() -> sb.handle(sp));
				}
			});
		} else if (ClientboundPacketPayload.class.isAssignableFrom(packet.clazz())) {
			registrar.playToClient(packet.type(), (StreamCodec<? super RegistryFriendlyByteBuf, T>) packet.codec(), (payload, ctx) -> {
				if (payload instanceof ClientboundPacketPayload cb) {
					CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> CatnipClientPacketHandler.handle(cb, ctx));
				}
			});
		}
	}

	public record PacketType<T extends BasePacketPayload>(
		CustomPacketPayload.Type<T> type,
		Class<T> clazz,
		StreamCodec<? super RegistryFriendlyByteBuf, T> codec
	) {
	}
}
