package lightpath.client;

import lightpath.network.BeaconListPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class BeaconTeleportClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(BeaconListPayload.TYPE, (payload, context) -> {
			if (OpenScreen.get(context.client()) instanceof BeaconTabs tabs) {
				tabs.lightpath$receive(payload);
			}
		});
	}
}
