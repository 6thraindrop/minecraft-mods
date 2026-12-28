package beaconteleport.client;

import beaconteleport.network.BeaconListPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class BeaconTeleportClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(BeaconListPayload.TYPE, (payload, context) -> {
			if (context.client().gui.screen() instanceof BeaconTabs tabs) {
				tabs.beaconteleport$receive(payload);
			}
		});
	}
}
