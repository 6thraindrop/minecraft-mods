package cointrade.client;

import cointrade.BulkTradePayload;
import cointrade.ExchangePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

/** 서버에 보내는 요청. */
public final class ClientNetwork {
	private ClientNetwork() {
	}

	static void send(final ExchangePayload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ClientPlayNetworking.send(ExchangePayload.ID, buffer);
	}

	public static void send(final BulkTradePayload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ClientPlayNetworking.send(BulkTradePayload.ID, buffer);
	}
}
