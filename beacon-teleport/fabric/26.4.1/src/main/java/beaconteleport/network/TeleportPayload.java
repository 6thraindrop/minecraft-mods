package beaconteleport.network;

import beaconteleport.BeaconTeleport;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TeleportPayload(int containerId, GlobalPos target) implements CustomPacketPayload {
	public static final Type<TeleportPayload> TYPE = new Type<>(BeaconTeleport.id("teleport"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TeleportPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, TeleportPayload::containerId, GlobalPos.STREAM_CODEC, TeleportPayload::target, TeleportPayload::new
	);

	@Override
	public Type<TeleportPayload> type() {
		return TYPE;
	}
}
