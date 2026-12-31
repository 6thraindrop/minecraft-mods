package lightpath.network;

import lightpath.BeaconTeleport;
import lightpath.TeleportSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record UpdateSettingsPayload(int containerId, TeleportSettings settings) implements Payload {
	public static final ResourceLocation ID = BeaconTeleport.id("update_settings");

	static UpdateSettingsPayload read(final FriendlyByteBuf buffer) {
		return new UpdateSettingsPayload(buffer.readVarInt(), readSettings(buffer));
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		writeSettings(buffer, this.settings);
	}

	static TeleportSettings readSettings(final FriendlyByteBuf buffer) {
		return new TeleportSettings(
			buffer.readEnum(TeleportSettings.Visibility.class),
			buffer.readEnum(TeleportSettings.CostType.class),
			buffer.readVarInt(),
			buffer.readVarInt(),
			buffer.readBoolean()
		);
	}

	static void writeSettings(final FriendlyByteBuf buffer, final TeleportSettings settings) {
		buffer.writeEnum(settings.visibility());
		buffer.writeEnum(settings.cost());
		buffer.writeVarInt(settings.xpLevels());
		buffer.writeVarInt(settings.xpBlocksPerExtraLevel());
		buffer.writeBoolean(settings.crossDimension());
	}
}
