package grindset.registry;

import grindset.GrindsetVillager;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * 등록소 화면에서 거래했다. {@code merged}면 다른 주민의 같은 거래까지 이어서 한다.
 * {@code shownPrice}는 플레이어가 화면에서 본 첫 재료의 개수로, 그 사이에 값이 올랐으면 거래하지 않는다.
 */
public record RegistryTradePayload(int containerId, UUID villager, int offer, boolean merged, boolean many, int shownPrice) implements CustomPacketPayload {
	public static final Type<RegistryTradePayload> TYPE = new Type<>(GrindsetVillager.id("registry_trade"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RegistryTradePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RegistryTradePayload::containerId,
		UUIDUtil.STREAM_CODEC, RegistryTradePayload::villager,
		ByteBufCodecs.VAR_INT, RegistryTradePayload::offer,
		ByteBufCodecs.BOOL, RegistryTradePayload::merged,
		ByteBufCodecs.BOOL, RegistryTradePayload::many,
		ByteBufCodecs.VAR_INT, RegistryTradePayload::shownPrice,
		RegistryTradePayload::new
	);

	@Override
	public Type<RegistryTradePayload> type() {
		return TYPE;
	}
}
