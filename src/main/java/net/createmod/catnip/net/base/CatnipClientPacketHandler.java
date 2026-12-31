package net.createmod.catnip.net.base;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

final class CatnipClientPacketHandler {
	private CatnipClientPacketHandler() {
	}

	static void handle(ClientboundPacketPayload payload, IPayloadContext ctx) {
		ctx.enqueueWork(() -> payload.handle(Minecraft.getInstance().player));
	}
}
