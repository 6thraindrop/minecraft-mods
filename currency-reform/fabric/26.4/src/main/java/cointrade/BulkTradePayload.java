package cointrade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 거래 목록에서 단축키로 거래했다. {@code many}가 거짓이면 한 번만 거래한다. */
public record BulkTradePayload(int containerId, int offer, boolean many) implements CustomPacketPayload {
	public static final Type<BulkTradePayload> TYPE = new Type<>(CoinVillageTrade.id("bulk_trade"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BulkTradePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, BulkTradePayload::containerId,
		ByteBufCodecs.VAR_INT, BulkTradePayload::offer,
		ByteBufCodecs.BOOL, BulkTradePayload::many,
		BulkTradePayload::new
	);

	@Override
	public Type<BulkTradePayload> type() {
		return TYPE;
	}
}
