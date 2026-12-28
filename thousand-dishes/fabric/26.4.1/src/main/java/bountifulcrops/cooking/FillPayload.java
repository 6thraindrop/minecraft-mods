package bountifulcrops.cooking;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/**
 * 도구 화면의 요리법 목록에서 요리를 눌렀다.
 *
 * @param many 1개분이 아니라 가진 만큼 채울지
 */
public record FillPayload(int containerId, ResourceKey<Recipe<?>> recipe, boolean many) implements CustomPacketPayload {
	public static final Type<FillPayload> TYPE = new Type<>(BountifulCooking.id("fill"));
	static final StreamCodec<RegistryFriendlyByteBuf, FillPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, FillPayload::containerId,
		ResourceKey.streamCodec(Registries.RECIPE), FillPayload::recipe,
		ByteBufCodecs.BOOL, FillPayload::many,
		FillPayload::new
	);

	@Override
	public Type<FillPayload> type() {
		return TYPE;
	}
}
