package net.createmod.catnip.platform;

import java.util.Collection;
import java.util.function.Supplier;

import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.catnip.api.client.render.FluidRenderHelper;
import net.createmod.catnip.api.platform.Env;
import net.createmod.catnip.api.platform.Loader;
import net.createmod.catnip.api.platform.services.PlatformHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Local 26.1.2 compatibility layer delegating Catnip 1.x CatnipServices calls to Catnip 1.0.52 and NeoForge 26.1.2.
 */
public final class CatnipServices {
	public static final PlatformBridge PLATFORM = new PlatformBridge();
	public static final NetworkBridge NETWORK = new NetworkBridge();
	public static final FluidRendererBridge FLUID_RENDERER = new FluidRendererBridge();

	private CatnipServices() {}

	public static final class PlatformBridge {
		public Loader getLoader() {
			return PlatformHelper.INSTANCE.getLoader();
		}

		public Env getEnv() {
			return PlatformHelper.INSTANCE.getEnv();
		}

		public boolean isModLoaded(String modId) {
			return PlatformHelper.INSTANCE.isModLoaded(modId);
		}

		public boolean isDevelopmentEnvironment() {
			return PlatformHelper.INSTANCE.isDevelopmentEnvironment();
		}

		public void executeOnClientOnly(Supplier<Runnable> toRun) {
			PlatformHelper.INSTANCE.executeOnClientOnly(toRun);
		}

		public void executeOnServerOnly(Supplier<Runnable> toRun) {
			PlatformHelper.INSTANCE.executeOnServerOnly(toRun);
		}
	}

	public static final class NetworkBridge {
		public void sendToServer(CustomPacketPayload payload) {
			ClientPacketDistributor.sendToServer(payload);
		}

		public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
			PacketDistributor.sendToPlayer(player, payload);
		}

		public void sendToClients(Collection<ServerPlayer> players, CustomPacketPayload payload) {
			for (ServerPlayer player : players) {
				PacketDistributor.sendToPlayer(player, payload);
			}
		}

		public void sendToAllClients(CustomPacketPayload payload) {
			PacketDistributor.sendToAllPlayers(payload);
		}

		public void sendToClientsTrackingEntity(Entity entity, CustomPacketPayload payload) {
			PacketDistributor.sendToPlayersTrackingEntity(entity, payload);
		}

		public void sendToClientsTrackingAndSelf(Entity entity, CustomPacketPayload payload) {
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
		}

		public void sendToClientsTrackingChunk(ServerLevel level, ChunkPos chunkPos, CustomPacketPayload payload) {
			PacketDistributor.sendToPlayersTrackingChunk(level, chunkPos, payload);
		}

		public void sendToClientsAround(ServerLevel level, BlockPos pos, double radius, CustomPacketPayload payload) {
			PacketDistributor.sendToPlayersNear(level, null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, radius, payload);
		}
	}

	public static final class FluidRendererBridge {
		public void renderFluidBox(FluidStack fluidStack, float xMin, float yMin, float zMin, float xMax, float yMax, float zMax,
			MultiBufferSource buffer, PoseStack ms, int light, boolean renderBottom, boolean invertCull) {
			FluidRenderHelper.renderFluidBox(fluidStack.getFluid().defaultFluidState(), xMin, yMin, zMin, xMax, yMax, zMax,
				buffer, ms, light, renderBottom, invertCull);
		}
	}
}
