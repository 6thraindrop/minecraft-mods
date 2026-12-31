package grindset.registry;

import grindset.GrindsetVillager;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 등록소 화면의 명단에서 주민을 뺐다. */
public record RegistryRemovePayload(int containerId, UUID villager) implements CustomPacketPayload {
	public static final Type<RegistryRemovePayload> TYPE = new Type<>(GrindsetVillager.id("registry_remove"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RegistryRemovePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RegistryRemovePayload::containerId, UUIDUtil.STREAM_CODEC, RegistryRemovePayload::villager, RegistryRemovePayload::new
	);

	@Override
	public Type<RegistryRemovePayload> type() {
		return TYPE;
	}
}
