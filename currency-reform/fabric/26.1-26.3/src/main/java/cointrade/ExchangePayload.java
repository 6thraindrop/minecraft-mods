package cointrade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 거래 화면의 환전 버튼을 눌렀다. {@code many}는 Shift를 누른 채 눌렀다는 뜻이다. */
public record ExchangePayload(int containerId, int action, boolean many) implements CustomPacketPayload {
	public static final Type<ExchangePayload> TYPE = new Type<>(CoinVillageTrade.id("exchange"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ExchangePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, ExchangePayload::containerId,
		ByteBufCodecs.VAR_INT, ExchangePayload::action,
		ByteBufCodecs.BOOL, ExchangePayload::many,
		ExchangePayload::new
	);

	@Override
	public Type<ExchangePayload> type() {
		return TYPE;
	}
}
