package grindset.client;

import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderViewPayload;
import grindset.registry.RegistryViewPayload;
import grindset.registry.SellerView;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 서버와 주고받는 것. */
final class ClientNetwork {
	private ClientNetwork() {
	}

	static void init() {
		ClientPlayNetworking.registerGlobalReceiver(AutoTraderViewPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof AutoTraderMenu menu && menu.containerId == payload.containerId()) {
				menu.setView(payload);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(RegistryViewPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof SellerView menu && context.player().containerMenu.containerId == payload.containerId()) {
				menu.setSellers(payload.sellers());
			}
		});
	}

	static void send(final CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}
}
