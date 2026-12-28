package beaconteleport.network;

import beaconteleport.BeaconTeleport;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RequestListPayload(int containerId) implements CustomPacketPayload {
	public static final Type<RequestListPayload> TYPE = new Type<>(BeaconTeleport.id("request_list"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RequestListPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RequestListPayload::containerId, RequestListPayload::new
	);

	@Override
	public Type<RequestListPayload> type() {
		return TYPE;
	}
}
