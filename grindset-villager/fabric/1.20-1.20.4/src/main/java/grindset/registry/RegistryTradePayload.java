package grindset.registry;

import grindset.GrindsetVillager;
import grindset.Payload;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * 등록소 화면에서 거래했다. {@code merged}면 다른 주민의 같은 거래까지 이어서 한다.
 * {@code shownPrice}는 플레이어가 화면에서 본 첫 재료의 개수로, 그 사이에 값이 올랐으면 거래하지 않는다.
 */
public record RegistryTradePayload(int containerId, UUID villager, int offer, boolean merged, boolean many, int shownPrice) implements Payload {
	public static final ResourceLocation ID = GrindsetVillager.id("registry_trade");

	public static RegistryTradePayload read(final FriendlyByteBuf buffer) {
		return new RegistryTradePayload(buffer.readVarInt(), buffer.readUUID(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt());
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(final FriendlyByteBuf buffer) {
		buffer.writeVarInt(this.containerId);
		buffer.writeUUID(this.villager);
		buffer.writeVarInt(this.offer);
		buffer.writeBoolean(this.merged);
		buffer.writeBoolean(this.many);
		buffer.writeVarInt(this.shownPrice);
	}
}
