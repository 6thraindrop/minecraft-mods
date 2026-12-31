package cointrade;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** 화면이 서버에 보내는 요청. */
final class Network {
	private Network() {
	}

	static void init() {
		PayloadTypeRegistry.playC2S().register(ExchangePayload.TYPE, ExchangePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ExchangePayload.TYPE, (payload, context) -> Exchange.handle(context.player(), payload));
		PayloadTypeRegistry.playC2S().register(BulkTradePayload.TYPE, BulkTradePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BulkTradePayload.TYPE, (payload, context) -> BulkTrade.handle(context.player(), payload));
	}
}
