package bountifulcrops.cooking;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 도구 화면의 요리법 목록에서 요리를 눌렀다.
 *
 * @param many 1개분이 아니라 가진 만큼 채울지
 */
public record FillPayload(int containerId, ResourceLocation recipe, boolean many) implements CustomPacketPayload {
	public static final Type<FillPayload> TYPE = new Type<>(BountifulCooking.id("fill"));
	private static final StreamCodec<RegistryFriendlyByteBuf, FillPayload> CODEC = StreamCodec.of((buffer, payload) -> {
		buffer.writeVarInt(payload.containerId);
		buffer.writeUtf(payload.recipe.toString());
		buffer.writeVarInt(payload.many ? 1 : 0);
	}, buffer -> new FillPayload(buffer.readVarInt(), ResourceLocation.tryParse(buffer.readUtf()), buffer.readVarInt() != 0));

	static void register() {
		PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> MachineMenu.fill(context.player(), payload.containerId, payload.recipe, payload.many));
	}

	@Override
	public Type<FillPayload> type() {
		return TYPE;
	}
}
