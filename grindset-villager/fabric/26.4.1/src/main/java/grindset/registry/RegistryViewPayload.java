package grindset.registry;

import grindset.GrindsetVillager;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 등록소 화면에 보여 줄 명단과 거래. */
public record RegistryViewPayload(int containerId, List<Seller> sellers) implements CustomPacketPayload {
	public static final Type<RegistryViewPayload> TYPE = new Type<>(GrindsetVillager.id("registry_view"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RegistryViewPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RegistryViewPayload::containerId,
		Seller.STREAM_CODEC.apply(ByteBufCodecs.list(RegistryBook.LIMIT)), RegistryViewPayload::sellers,
		RegistryViewPayload::new
	);

	@Override
	public Type<RegistryViewPayload> type() {
		return TYPE;
	}
}
