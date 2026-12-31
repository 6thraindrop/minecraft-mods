package lightpath.network;

import lightpath.BeaconTeleport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Names the beacon whose screen is open; a blank name removes it. */
public record RenamePayload(int containerId, String name) implements Payload {
	/** The same as on an anvil. */
	public static final int MAX_NAME_LENGTH = 50;
	public static final ResourceLocation ID = BeaconTeleport.id("rename");

	static RenamePayload read(final FriendlyByteBuf buffer) {
		return new RenamePayload(buffer.readVarInt(), buffer.readUtf(MAX_NAME_LENGTH));
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeUtf(this.name, MAX_NAME_LENGTH);
	}
}
