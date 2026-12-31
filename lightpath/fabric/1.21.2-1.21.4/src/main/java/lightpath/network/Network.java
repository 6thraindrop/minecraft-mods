package lightpath.network;

import lightpath.TeleportService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class Network {
	private Network() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(RequestListPayload.TYPE, RequestListPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(TeleportPayload.TYPE, TeleportPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(UpdateSettingsPayload.TYPE, UpdateSettingsPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(RenamePayload.TYPE, RenamePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BeaconListPayload.TYPE, BeaconListPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(RequestListPayload.TYPE, (payload, context) ->
			TeleportService.requestList(context.player(), payload.containerId()));
		ServerPlayNetworking.registerGlobalReceiver(TeleportPayload.TYPE, (payload, context) ->
			TeleportService.teleport(context.player(), payload.containerId(), payload.target()));
		ServerPlayNetworking.registerGlobalReceiver(UpdateSettingsPayload.TYPE, (payload, context) ->
			TeleportService.updateSettings(context.player(), payload.containerId(), payload.settings()));
		ServerPlayNetworking.registerGlobalReceiver(RenamePayload.TYPE, (payload, context) ->
			TeleportService.rename(context.player(), payload.containerId(), payload.name()));
	}

	public static void send(final ServerPlayer player, final BeaconListPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}
}
