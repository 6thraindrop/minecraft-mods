package lightpath.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Something the server and the client send each other. */
public interface Payload {
	ResourceLocation id();

	void write(FriendlyByteBuf buffer);
}
