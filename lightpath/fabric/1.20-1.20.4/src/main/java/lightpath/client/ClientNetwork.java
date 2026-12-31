package lightpath.client;

import lightpath.network.BeaconListPayload;
import lightpath.network.Payload;
import lightpath.network.RequestListPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

public final class ClientNetwork {
	private ClientNetwork() {
	}

	/** Whether the server has the mod too. */
	public static boolean canSend() {
		return ClientPlayNetworking.canSend(RequestListPayload.ID);
	}

	public static void send(final Payload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ClientPlayNetworking.send(payload.id(), buffer);
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BeaconListPayload.ID, (client, listener, buffer, sender) -> {
			BeaconListPayload payload = BeaconListPayload.read(buffer);
			client.execute(() -> {
				if (client.screen instanceof BeaconTabs tabs) {
					tabs.lightpath$receive(payload);
				}
			});
		});
	}
}
