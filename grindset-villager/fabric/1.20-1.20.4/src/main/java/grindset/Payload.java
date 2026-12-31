package grindset;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 서버와 화면이 주고받는 것. */
public interface Payload {
	ResourceLocation id();

	void write(FriendlyByteBuf buffer);
}
