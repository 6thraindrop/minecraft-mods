package grindset.registry;

import grindset.GrindsetVillager;
import grindset.Payload;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 등록소 화면의 명단에서 주민을 뺐다. */
public record RegistryRemovePayload(int containerId, UUID villager) implements Payload {
	public static final ResourceLocation ID = GrindsetVillager.id("registry_remove");

	public static RegistryRemovePayload read(final FriendlyByteBuf buffer) {
		return new RegistryRemovePayload(buffer.readVarInt(), buffer.readUUID());
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeUUID(this.villager);
	}
}
