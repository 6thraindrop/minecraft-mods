package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 서버가 플레이어의 게임에 알려주는 지금 사계절. 열대의 우기와 건기는 받은 쪽에서 바이옴을 보고 정한다. 색과 눈을 그리는 데 쓴다. */
public record SeasonPayload(Season season) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SeasonPayload> TYPE =
		new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(BountifulSeasons.ID, "season"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SeasonPayload> CODEC =
		StreamCodec.of((buffer, payload) -> buffer.writeEnum(payload.season), buffer -> new SeasonPayload(buffer.readEnum(Season.class)));

	static void register() {
		PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
	}

	static void send(final ServerPlayer player, final Season season) {
		ServerPlayNetworking.send(player, new SeasonPayload(season));
	}

	@Override
	public CustomPacketPayload.Type<SeasonPayload> type() {
		return TYPE;
	}
}
