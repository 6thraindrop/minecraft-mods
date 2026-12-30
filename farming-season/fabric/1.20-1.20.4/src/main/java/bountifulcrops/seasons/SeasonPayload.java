package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 서버가 플레이어의 게임에 알려주는 지금 사계절. 열대의 우기와 건기는 받은 쪽에서 바이옴을 보고 정한다. 색과 눈을 그리는 데 쓴다. */
public final class SeasonPayload {
	private static final ResourceLocation ID = new ResourceLocation(BountifulSeasons.ID, "season");

	private SeasonPayload() {
	}

	static void register() {
	}

	static void send(final ServerPlayer player, final Season season) {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		buffer.writeEnum(season);
		ServerPlayNetworking.send(player, ID, buffer);
	}

	/** 플레이어의 게임에서만 부른다. */
	static void receive(final Consumer<Season> then) {
		ClientPlayNetworking.registerGlobalReceiver(ID, (client, listener, buffer, sender) -> {
			Season season = buffer.readEnum(Season.class);
			client.execute(() -> then.accept(season));
		});
	}
}
