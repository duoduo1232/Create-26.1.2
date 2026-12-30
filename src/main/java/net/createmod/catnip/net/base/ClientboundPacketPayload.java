package net.createmod.catnip.net.base;

import net.minecraft.client.player.LocalPlayer;

public interface ClientboundPacketPayload extends BasePacketPayload {
	void handle(LocalPlayer player);
}
