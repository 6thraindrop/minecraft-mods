package lightpath.network;

import io.netty.buffer.ByteBuf;
import lightpath.BeaconTeleport;
import lightpath.TeleportSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UpdateSettingsPayload(int containerId, TeleportSettings settings) implements CustomPacketPayload {
	public static final Type<UpdateSettingsPayload> TYPE = new Type<>(BeaconTeleport.id("update_settings"));
	static final StreamCodec<ByteBuf, TeleportSettings> SETTINGS_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT.map(index -> TeleportSettings.Visibility.values()[index], TeleportSettings.Visibility::ordinal), TeleportSettings::visibility,
		ByteBufCodecs.VAR_INT.map(index -> TeleportSettings.CostType.values()[index], TeleportSettings.CostType::ordinal), TeleportSettings::cost,
		ByteBufCodecs.VAR_INT, TeleportSettings::xpLevels,
		ByteBufCodecs.VAR_INT, TeleportSettings::xpBlocksPerExtraLevel,
		ByteBufCodecs.BOOL, TeleportSettings::crossDimension,
		TeleportSettings::new
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, UpdateSettingsPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, UpdateSettingsPayload::containerId,
		SETTINGS_CODEC, UpdateSettingsPayload::settings,
		UpdateSettingsPayload::new
	);

	@Override
	public Type<UpdateSettingsPayload> type() {
		return TYPE;
	}
}
