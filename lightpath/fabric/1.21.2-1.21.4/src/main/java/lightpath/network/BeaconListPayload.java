package lightpath.network;

import java.util.List;
import java.util.Optional;
import lightpath.BeaconTeleport;
import lightpath.TeleportSettings;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Everything the teleport and settings tabs show.
 *
 * @param name the name of the open beacon itself
 * @param cooldown ticks until the player may teleport again
 * @param notice why the last teleport was refused, if it was
 */
public record BeaconListPayload(
	int containerId,
	TeleportSettings settings,
	boolean canEdit,
	Optional<Component> name,
	boolean canRename,
	int cooldown,
	List<Entry> beacons,
	Optional<Component> notice
) implements CustomPacketPayload {
	public static final Type<BeaconListPayload> TYPE = new Type<>(BeaconTeleport.id("beacon_list"));
	private static final StreamCodec<RegistryFriendlyByteBuf, List<Entry>> ENTRIES_CODEC = Entry.CODEC.apply(ByteBufCodecs.list());
	/** By hand, because older versions cannot join as many parts. */
	public static final StreamCodec<RegistryFriendlyByteBuf, BeaconListPayload> CODEC = StreamCodec.of((buffer, payload) -> {
		buffer.writeVarInt(payload.containerId);
		UpdateSettingsPayload.SETTINGS_CODEC.encode(buffer, payload.settings);
		buffer.writeBoolean(payload.canEdit);
		ComponentSerialization.OPTIONAL_STREAM_CODEC.encode(buffer, payload.name);
		buffer.writeBoolean(payload.canRename);
		buffer.writeVarInt(payload.cooldown);
		ENTRIES_CODEC.encode(buffer, payload.beacons);
		ComponentSerialization.OPTIONAL_STREAM_CODEC.encode(buffer, payload.notice);
	}, buffer -> new BeaconListPayload(
		buffer.readVarInt(),
		UpdateSettingsPayload.SETTINGS_CODEC.decode(buffer),
		buffer.readBoolean(),
		ComponentSerialization.OPTIONAL_STREAM_CODEC.decode(buffer),
		buffer.readBoolean(),
		buffer.readVarInt(),
		ENTRIES_CODEC.decode(buffer),
		ComponentSerialization.OPTIONAL_STREAM_CODEC.decode(buffer)
	));

	@Override
	public Type<BeaconListPayload> type() {
		return TYPE;
	}

	public record Entry(GlobalPos pos, Optional<Component> name, int distance, int xpCost) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
			GlobalPos.STREAM_CODEC, Entry::pos,
			ComponentSerialization.OPTIONAL_STREAM_CODEC, Entry::name,
			ByteBufCodecs.VAR_INT, Entry::distance,
			ByteBufCodecs.VAR_INT, Entry::xpCost,
			Entry::new
		);
	}
}
