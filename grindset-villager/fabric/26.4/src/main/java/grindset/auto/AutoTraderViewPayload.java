package grindset.auto;

import grindset.GrindsetVillager;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.trading.MerchantOffer;

/** 자동 거래기 화면에 보여 줄 잔액, 경험치, 상태, 고른 거래, 닿아 있는 등록소 수. */
public record AutoTraderViewPayload(int containerId, long balance, int xp, Status status, Optional<MerchantOffer> trade, int registries)
	implements CustomPacketPayload {
	public static final Type<AutoTraderViewPayload> TYPE = new Type<>(GrindsetVillager.id("auto_trader_view"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AutoTraderViewPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, AutoTraderViewPayload::containerId,
		ByteBufCodecs.VAR_LONG, AutoTraderViewPayload::balance,
		ByteBufCodecs.VAR_INT, AutoTraderViewPayload::xp,
		ByteBufCodecs.idMapper(index -> Status.values()[index], Status::ordinal), AutoTraderViewPayload::status,
		MerchantOffer.STREAM_CODEC.apply(ByteBufCodecs::optional), AutoTraderViewPayload::trade,
		ByteBufCodecs.VAR_INT, AutoTraderViewPayload::registries,
		AutoTraderViewPayload::new
	);

	@Override
	public Type<AutoTraderViewPayload> type() {
		return TYPE;
	}
}
