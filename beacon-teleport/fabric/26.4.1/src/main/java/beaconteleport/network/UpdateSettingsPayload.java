package beaconteleport.network;

import beaconteleport.BeaconTeleport;
import beaconteleport.TeleportSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UpdateSettingsPayload(int containerId, TeleportSettings settings) implements CustomPacketPayload {
	public static final Type<UpdateSettingsPayload> TYPE = new Type<>(BeaconTeleport.id("update_settings"));
	public static final StreamCodec<RegistryFriendlyByteBuf, UpdateSettingsPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, UpdateSettingsPayload::containerId,
		TeleportSettings.STREAM_CODEC, UpdateSettingsPayload::settings,
		UpdateSettingsPayload::new
	);

	@Override
	public Type<UpdateSettingsPayload> type() {
		return TYPE;
	}
}
