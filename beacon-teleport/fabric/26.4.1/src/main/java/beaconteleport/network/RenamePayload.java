package beaconteleport.network;

import beaconteleport.BeaconTeleport;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Names the beacon whose screen is open; a blank name removes it. */
public record RenamePayload(int containerId, String name) implements CustomPacketPayload {
	/** The same as on an anvil. */
	public static final int MAX_NAME_LENGTH = 50;
	public static final Type<RenamePayload> TYPE = new Type<>(BeaconTeleport.id("rename"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RenamePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RenamePayload::containerId, ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), RenamePayload::name, RenamePayload::new
	);

	@Override
	public Type<RenamePayload> type() {
		return TYPE;
	}
}
