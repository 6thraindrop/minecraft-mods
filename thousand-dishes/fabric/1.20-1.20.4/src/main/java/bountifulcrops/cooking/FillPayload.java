package bountifulcrops.cooking;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * 도구 화면의 요리법 목록에서 요리를 눌렀다.
 *
 * @param many 1개분이 아니라 가진 만큼 채울지
 */
public record FillPayload(int containerId, ResourceLocation recipe, boolean many) {
	public static final ResourceLocation ID = BountifulCooking.id("fill");

	public FriendlyByteBuf write() {
		FriendlyByteBuf buffer = PacketByteBufs.create();
		buffer.writeVarInt(this.containerId);
		buffer.writeResourceLocation(this.recipe);
		buffer.writeBoolean(this.many);
		return buffer;
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, listener, buffer, sender) -> {
			int containerId = buffer.readVarInt();
			ResourceLocation recipe = buffer.readResourceLocation();
			boolean many = buffer.readBoolean();
			server.execute(() -> MachineMenu.fill(player, containerId, recipe, many));
		});
	}
}
