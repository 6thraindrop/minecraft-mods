package grindset.client;

import grindset.Payload;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderViewPayload;
import grindset.registry.RegistryViewPayload;
import grindset.registry.SellerView;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

/** 서버와 주고받는 것. */
final class ClientNetwork {
	private ClientNetwork() {
	}

	static void init() {
		ClientPlayNetworking.registerGlobalReceiver(AutoTraderViewPayload.ID, (client, listener, buffer, sender) -> {
			AutoTraderViewPayload payload = AutoTraderViewPayload.read(buffer);
			client.execute(() -> {
				if (client.player != null && client.player.containerMenu instanceof AutoTraderMenu menu && menu.containerId == payload.containerId()) {
					menu.setView(payload);
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(RegistryViewPayload.ID, (client, listener, buffer, sender) -> {
			RegistryViewPayload payload = RegistryViewPayload.read(buffer);
			client.execute(() -> {
				if (client.player != null && client.player.containerMenu instanceof SellerView menu && client.player.containerMenu.containerId == payload.containerId()) {
					menu.setSellers(payload.sellers());
				}
			});
		});
	}

	static void send(final Payload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ClientPlayNetworking.send(payload.id(), buffer);
	}
}
