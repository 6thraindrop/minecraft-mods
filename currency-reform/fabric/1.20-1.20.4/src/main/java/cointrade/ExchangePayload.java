package cointrade;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 거래 화면의 환전 버튼을 눌렀다. {@code many}는 Shift를 누른 채 눌렀다는 뜻이다. */
public record ExchangePayload(int containerId, int action, boolean many) {
	public static final ResourceLocation ID = CoinVillageTrade.id("exchange");

	static ExchangePayload read(final FriendlyByteBuf buffer) {
		return new ExchangePayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
	}

	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeVarInt(this.action);
		buffer.writeBoolean(this.many);
	}
}
