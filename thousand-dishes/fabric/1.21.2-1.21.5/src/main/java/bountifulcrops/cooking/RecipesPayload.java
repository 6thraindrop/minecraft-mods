package bountifulcrops.cooking;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** 게임은 1.21.2부터 조리법을 플레이어의 게임에 보내지 않으므로, 요리책이 읽을 수 있게 보낸다. */
public record RecipesPayload(List<CookingRecipe.Named> recipes) implements CustomPacketPayload {
	public static final Type<RecipesPayload> TYPE = new Type<>(BountifulCooking.id("recipes"));
	private static final StreamCodec<RegistryFriendlyByteBuf, RecipesPayload> CODEC = StreamCodec.of((buffer, payload) -> {
		buffer.writeVarInt(payload.recipes.size());
		payload.recipes.forEach(named -> {
			buffer.writeUtf(named.id().toString());
			CookingRecipe.write(buffer, named.recipe());
		});
	}, buffer -> {
		List<CookingRecipe.Named> recipes = new ArrayList<>();
		for (int left = buffer.readVarInt(); left > 0; left--) {
			recipes.add(new CookingRecipe.Named(ResourceLocation.parse(buffer.readUtf()), CookingRecipe.read(buffer)));
		}
		return new RecipesPayload(recipes);
	});

	static void register() {
		PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
		// 접속할 때와 데이터를 다시 읽었을 때 불린다
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			if (ServerPlayNetworking.canSend(player, TYPE)) {
				List<CookingRecipe.Named> recipes = new ArrayList<>();
				CookingRecipe.all((ServerLevel)Game.level(player)).forEach((id, recipe) -> recipes.add(new CookingRecipe.Named(id, recipe)));
				ServerPlayNetworking.send(player, new RecipesPayload(recipes));
			}
		});
	}

	@Override
	public Type<RecipesPayload> type() {
		return TYPE;
	}
}
