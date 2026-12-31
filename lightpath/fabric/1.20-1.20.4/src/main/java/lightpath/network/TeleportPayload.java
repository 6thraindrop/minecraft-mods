package lightpath.network;

import lightpath.BeaconTeleport;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record TeleportPayload(int containerId, GlobalPos target) implements Payload {
	public static final ResourceLocation ID = BeaconTeleport.id("teleport");

	static TeleportPayload read(final FriendlyByteBuf buffer) {
		return new TeleportPayload(buffer.readVarInt(), buffer.readGlobalPos());
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeGlobalPos(this.target);
	}
}
