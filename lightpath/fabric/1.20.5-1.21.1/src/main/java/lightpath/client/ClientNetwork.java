package lightpath.client;

import lightpath.network.BeaconListPayload;
import lightpath.network.RequestListPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ClientNetwork {
	private ClientNetwork() {
	}

	/** Whether the server has the mod too. */
	public static boolean canSend() {
		return ClientPlayNetworking.canSend(RequestListPayload.TYPE);
	}

	public static void send(final CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BeaconListPayload.TYPE, (payload, context) -> {
			if (context.client().screen instanceof BeaconTabs tabs) {
				tabs.lightpath$receive(payload);
			}
		});
	}
}
