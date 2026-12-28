package grindset.auto;

import grindset.GrindsetVillager;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 자동 거래기 화면에서 되풀이할 거래를 골랐다. */
public record AutoTraderSelectPayload(int containerId, UUID villager, int offer) implements CustomPacketPayload {
	public static final Type<AutoTraderSelectPayload> TYPE = new Type<>(GrindsetVillager.id("auto_trader_select"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AutoTraderSelectPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, AutoTraderSelectPayload::containerId,
		UUIDUtil.STREAM_CODEC, AutoTraderSelectPayload::villager,
		ByteBufCodecs.VAR_INT, AutoTraderSelectPayload::offer,
		AutoTraderSelectPayload::new
	);

	@Override
	public Type<AutoTraderSelectPayload> type() {
		return TYPE;
	}
}
