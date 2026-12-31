package grindset.auto;

import grindset.GrindsetVillager;
import grindset.Payload;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 자동 거래기 화면에서 되풀이할 거래를 골랐다. */
public record AutoTraderSelectPayload(int containerId, UUID villager, int offer) implements Payload {
	public static final ResourceLocation ID = GrindsetVillager.id("auto_trader_select");

	public static AutoTraderSelectPayload read(final FriendlyByteBuf buffer) {
		return new AutoTraderSelectPayload(buffer.readVarInt(), buffer.readUUID(), buffer.readVarInt());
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
	}
}
