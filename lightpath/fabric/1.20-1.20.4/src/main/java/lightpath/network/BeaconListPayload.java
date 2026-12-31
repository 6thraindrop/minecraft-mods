package lightpath.network;

import java.util.List;
import java.util.Optional;
import lightpath.BeaconTeleport;
import lightpath.TeleportSettings;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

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
) implements Payload {
	public static final ResourceLocation ID = BeaconTeleport.id("beacon_list");

	public static BeaconListPayload read(final FriendlyByteBuf buffer) {
		return new BeaconListPayload(
			buffer.readVarInt(),
			UpdateSettingsPayload.readSettings(buffer),
			buffer.readBoolean(),
			readName(buffer),
			buffer.readBoolean(),
			buffer.readVarInt(),
			buffer.readList(Entry::read),
			readName(buffer)
		);
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		UpdateSettingsPayload.writeSettings(buffer, this.settings);
		buffer.writeBoolean(this.canEdit);
		writeName(buffer, this.name);
		buffer.writeBoolean(this.canRename);
		buffer.writeVarInt(this.cooldown);
		buffer.writeCollection(this.beacons, (to, entry) -> entry.write(to));
		writeName(buffer, this.notice);
	}

	private static Optional<Component> readName(final FriendlyByteBuf buffer) {
		return buffer.readOptional(FriendlyByteBuf::readComponent);
	}

	private static void writeName(final FriendlyByteBuf buffer, final Optional<Component> name) {
		buffer.writeOptional(name, FriendlyByteBuf::writeComponent);
	}

	public record Entry(GlobalPos pos, Optional<Component> name, int distance, int xpCost) {
		private static Entry read(final FriendlyByteBuf buffer) {
			return new Entry(buffer.readGlobalPos(), readName(buffer), buffer.readVarInt(), buffer.readVarInt());
		}

		private void write(final FriendlyByteBuf buffer) {
			buffer.writeGlobalPos(this.pos);
			writeName(buffer, this.name);
			buffer.writeVarInt(this.distance);
			buffer.writeVarInt(this.xpCost);
		}
	}
}
