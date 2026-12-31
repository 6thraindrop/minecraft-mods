package grindset;

import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderSelectPayload;
import grindset.auto.AutoTraderViewPayload;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryRemovePayload;
import grindset.registry.RegistryTradePayload;
import grindset.registry.RegistryViewPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** 서버와 화면이 주고받는 것. */
public final class Network {
	private Network() {
	}

	static void init() {
		PayloadTypeRegistry.playS2C().register(RegistryViewPayload.TYPE, RegistryViewPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(AutoTraderViewPayload.TYPE, AutoTraderViewPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(RegistryTradePayload.TYPE, RegistryTradePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(RegistryRemovePayload.TYPE, RegistryRemovePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(AutoTraderSelectPayload.TYPE, AutoTraderSelectPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RegistryTradePayload.TYPE, (payload, context) -> RegistryMenu.receive(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(RegistryRemovePayload.TYPE, (payload, context) -> RegistryMenu.receive(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(AutoTraderSelectPayload.TYPE, (payload, context) -> AutoTraderMenu.receive(context.player(), payload));
	}

	public static void send(final ServerPlayer player, final CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}
}
