package lightpath.network;

import lightpath.BeaconTeleport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record RequestListPayload(int containerId) implements Payload {
	public static final ResourceLocation ID = BeaconTeleport.id("request_list");

	static RequestListPayload read(final FriendlyByteBuf buffer) {
		return new RequestListPayload(buffer.readVarInt());
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
	}
}
