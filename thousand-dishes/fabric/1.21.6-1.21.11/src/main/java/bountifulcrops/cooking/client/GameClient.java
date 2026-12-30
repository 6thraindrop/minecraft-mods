package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookingRecipe;
import bountifulcrops.cooking.FillPayload;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.RecipesPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Block;

/** 플레이어의 게임에서 버전마다 부르는 방법이 다른 것. */
final class GameClient {
	/** 서버가 보내 준 조리법. */
	private static List<CookingRecipe.Named> recipes = List.of();

	private GameClient() {
	}

	/** {@code blocks}는 그림에 투명한 곳이 있는 블록이다. */
	static void init(final Block... blocks) {
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, blocks);
		BlockEntityRenderers.register(BountifulCooking.HAND_TOOL_ENTITY, context -> renderer(context));
		ClientPlayNetworking.registerGlobalReceiver(RecipesPayload.TYPE, (payload, context) -> recipes = payload.recipes());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> recipes = List.of());
	}

	@SuppressWarnings("unchecked")
	private static BlockEntityRenderer<HandToolBlockEntity, HandToolRenderer.State> renderer(final net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
		return OldHandToolRenderer.isNeeded() ? (BlockEntityRenderer<HandToolBlockEntity, HandToolRenderer.State>)(BlockEntityRenderer<?, ?>)new OldHandToolRenderer() : new HandToolRenderer(context);
	}

	static List<CookingRecipe.Named> recipes(final Minecraft client) {
		return recipes;
	}

	static void send(final FillPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	static boolean shift() {
		return OldKeys.shift();
	}
}
