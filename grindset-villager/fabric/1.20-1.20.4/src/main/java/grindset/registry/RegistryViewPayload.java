package grindset.registry;

import grindset.GrindsetVillager;
import grindset.Payload;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 등록소 화면에 보여 줄 명단과 거래. */
public record RegistryViewPayload(int containerId, List<Seller> sellers) implements Payload {
	public static final ResourceLocation ID = GrindsetVillager.id("registry_view");

	public static RegistryViewPayload read(final FriendlyByteBuf buffer) {
		return new RegistryViewPayload(buffer.readVarInt(), buffer.readList(Seller::read));
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeCollection(this.sellers, (to, seller) -> seller.write(to));
	}
}
