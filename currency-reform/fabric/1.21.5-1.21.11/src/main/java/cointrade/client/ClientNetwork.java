package cointrade.client;

import cointrade.BulkTradePayload;
import cointrade.ExchangePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** 서버에 보내는 요청. */
public final class ClientNetwork {
	private ClientNetwork() {
	}

	static void send(final ExchangePayload payload) {
		ClientPlayNetworking.send(payload);
	}

	public static void send(final BulkTradePayload payload) {
		ClientPlayNetworking.send(payload);
	}
}
