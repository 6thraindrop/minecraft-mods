package beaconteleport.network;

import beaconteleport.BeaconTeleport;
import beaconteleport.TeleportSettings;
import java.util.List;
import java.util.Optional;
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
	public static final int MAX_PACKET_SIZE = 1 << 20;
	public static final StreamCodec<RegistryFriendlyByteBuf, BeaconListPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, BeaconListPayload::containerId,
		TeleportSettings.STREAM_CODEC, BeaconListPayload::settings,
		ByteBufCodecs.BOOL, BeaconListPayload::canEdit,
		ComponentSerialization.OPTIONAL_STREAM_CODEC, BeaconListPayload::name,
		ByteBufCodecs.BOOL, BeaconListPayload::canRename,
		ByteBufCodecs.VAR_INT, BeaconListPayload::cooldown,
		Entry.CODEC.apply(ByteBufCodecs.list()), BeaconListPayload::beacons,
		ComponentSerialization.OPTIONAL_STREAM_CODEC, BeaconListPayload::notice,
		BeaconListPayload::new
	);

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
