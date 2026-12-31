package cointrade;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 화면이 서버에 보내는 요청. */
final class Network {
	private Network() {
	}

	static void init() {
		listen(ExchangePayload.ID, ExchangePayload::read, Exchange::handle);
		listen(BulkTradePayload.ID, BulkTradePayload::read, BulkTrade::handle);
	}

	private static <T> void listen(final ResourceLocation id, final Function<FriendlyByteBuf, T> read, final BiConsumer<ServerPlayer, T> handler) {
		ServerPlayNetworking.registerGlobalReceiver(id, (server, player, listener, buffer, sender) -> {
			T payload = read.apply(buffer);
			server.execute(() -> handler.accept(player, payload));
		});
	}
}
