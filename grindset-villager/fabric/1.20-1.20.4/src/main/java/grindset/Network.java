package grindset;

import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderSelectPayload;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryRemovePayload;
import grindset.registry.RegistryTradePayload;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 서버와 화면이 주고받는 것. */
public final class Network {
	private Network() {
	}

	static void init() {
		listen(RegistryTradePayload.ID, RegistryTradePayload::read, RegistryMenu::receive);
		listen(RegistryRemovePayload.ID, RegistryRemovePayload::read, RegistryMenu::receive);
		listen(AutoTraderSelectPayload.ID, AutoTraderSelectPayload::read, AutoTraderMenu::receive);
	}

	private static <T> void listen(final ResourceLocation id, final Function<FriendlyByteBuf, T> read, final BiConsumer<ServerPlayer, T> handler) {
		ServerPlayNetworking.registerGlobalReceiver(id, (server, player, listener, buffer, sender) -> {
			T payload = read.apply(buffer);
			server.execute(() -> handler.accept(player, payload));
		});
	}

	public static void send(final ServerPlayer player, final Payload payload) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		payload.write(buffer);
		ServerPlayNetworking.send(player, payload.id(), buffer);
	}
}
