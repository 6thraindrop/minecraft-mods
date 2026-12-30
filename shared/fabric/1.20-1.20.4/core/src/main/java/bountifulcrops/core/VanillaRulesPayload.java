package bountifulcrops.core;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 서버가 플레이어의 게임에 알려주는 바닐라 작물 규칙. 수확이나 뼛가루가 되는지를 서버와 똑같이 판단하는 데 쓴다. */
final class VanillaRulesPayload {
	private static final ResourceLocation ID = new ResourceLocation(BountifulCore.ID, "vanilla_crop_rules");

	private VanillaRulesPayload() {
	}

	static void register() {
	}

	static void send(final ServerPlayer player, final boolean enabled) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		buffer.writeBoolean(enabled);
		ServerPlayNetworking.send(player, ID, buffer);
	}

	/** 플레이어의 게임에서만 부른다. */
	static void receive(final Consumer<Boolean> then) {
		ClientPlayNetworking.registerGlobalReceiver(ID, (client, listener, buffer, sender) -> {
			boolean enabled = buffer.readBoolean();
			client.execute(() -> then.accept(enabled));
		});
	}
}
