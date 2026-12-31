package lightpath.network;

import java.util.function.BiConsumer;
import java.util.function.Function;
import lightpath.TeleportService;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class Network {
	private Network() {
	}

	public static void register() {
		listen(RequestListPayload.ID, RequestListPayload::read, (player, payload) -> TeleportService.requestList(player, payload.containerId()));
		listen(TeleportPayload.ID, TeleportPayload::read, (player, payload) -> TeleportService.teleport(player, payload.containerId(), payload.target()));
		listen(UpdateSettingsPayload.ID, UpdateSettingsPayload::read, (player, payload) ->
			TeleportService.updateSettings(player, payload.containerId(), payload.settings()));
		listen(RenamePayload.ID, RenamePayload::read, (player, payload) -> TeleportService.rename(player, payload.containerId(), payload.name()));
	}

	private static <T> void listen(final ResourceLocation id, final Function<FriendlyByteBuf, T> read, final BiConsumer<ServerPlayer, T> handler) {
		ServerPlayNetworking.registerGlobalReceiver(id, (server, player, listener, buffer, sender) -> {
			T payload = read.apply(buffer);
			server.execute(() -> handler.accept(player, payload));
		});
	}

	public static void send(final ServerPlayer player, final BeaconListPayload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ServerPlayNetworking.send(player, payload.id(), buffer);
	}
}
