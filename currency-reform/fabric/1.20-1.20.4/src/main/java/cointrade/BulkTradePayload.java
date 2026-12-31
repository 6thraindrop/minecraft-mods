package cointrade;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 거래 목록에서 단축키로 거래했다. {@code many}가 거짓이면 한 번만 거래한다. */
public record BulkTradePayload(int containerId, int offer, boolean many) {
	public static final ResourceLocation ID = CoinVillageTrade.id("bulk_trade");

	static BulkTradePayload read(final FriendlyByteBuf buffer) {
		return new BulkTradePayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
	}

	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeVarInt(this.offer);
		buffer.writeBoolean(this.many);
	}
}
