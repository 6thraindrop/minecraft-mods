package bountifulcrops.core;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 서버가 플레이어의 게임에 알려주는 바닐라 작물 규칙. 수확이나 뼛가루가 되는지를 서버와 똑같이 판단하는 데 쓴다. */
record VanillaRulesPayload(boolean enabled) implements CustomPacketPayload {
	static final CustomPacketPayload.Type<VanillaRulesPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BountifulCore.ID, "vanilla_crop_rules"));
	static final StreamCodec<RegistryFriendlyByteBuf, VanillaRulesPayload> CODEC =
		StreamCodec.of((buffer, payload) -> buffer.writeBoolean(payload.enabled), buffer -> new VanillaRulesPayload(buffer.readBoolean()));

	@Override
	public CustomPacketPayload.Type<VanillaRulesPayload> type() {
		return TYPE;
	}
}
