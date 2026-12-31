package lightpath.client;

import net.fabricmc.api.ClientModInitializer;

public class BeaconTeleportClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientNetwork.register();
	}
}
