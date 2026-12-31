package grindset.auto;

import grindset.GrindsetVillager;
import grindset.Payload;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 자동 거래기 화면에 보여 줄 잔액, 경험치, 상태, 고른 거래, 닿아 있는 등록소 수. */
public record AutoTraderViewPayload(int containerId, long balance, int xp, Status status, Optional<MerchantOffer> trade, int registries) implements Payload {
	public static final ResourceLocation ID = GrindsetVillager.id("auto_trader_view");

	public static AutoTraderViewPayload read(final FriendlyByteBuf buffer) {
		return new AutoTraderViewPayload(
			buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(), buffer.readEnum(Status.class), MerchantOffers.createFromStream(buffer).stream().findFirst(), buffer.readVarInt()
		);
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeVarLong(this.balance);
		buffer.writeVarInt(this.xp);
		buffer.writeEnum(this.status);
		MerchantOffers trades = new MerchantOffers();
		this.trade.ifPresent(trades::add);
		trades.writeToStream(buffer);
		buffer.writeVarInt(this.registries);
	}
}
