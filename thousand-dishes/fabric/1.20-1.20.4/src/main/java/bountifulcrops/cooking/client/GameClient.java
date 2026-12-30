package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookingRecipe;
import bountifulcrops.cooking.FillPayload;
import bountifulcrops.cooking.Game;
import java.util.List;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.Block;

/** 플레이어의 게임에서 버전마다 부르는 방법이 다른 것. */
final class GameClient {
	private GameClient() {
	}

	/** {@code blocks}는 그림에 투명한 곳이 있는 블록이다. */
	static void init(final Block... blocks) {
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), blocks);
		BlockEntityRenderers.register(BountifulCooking.HAND_TOOL_ENTITY, context -> new HandToolRenderer());
		ItemTooltipCallback.EVENT.register((stack, flag, lines) -> lines.addAll(Math.min(1, lines.size()), Game.LORE.getOrDefault(stack.getItem(), List.of())));
	}

	/** 이 버전까지는 게임이 조리법을 스스로 받아 둔다. */
	static List<CookingRecipe.Named> recipes(final Minecraft client) {
		return client.level == null ? List.of() : Game.recipes(client.level).entrySet().stream().map(entry -> new CookingRecipe.Named(entry.getKey(), entry.getValue())).toList();
	}

	static void send(final FillPayload payload) {
		ClientPlayNetworking.send(FillPayload.ID, payload.write());
	}

	static boolean shift() {
		return Screen.hasShiftDown();
	}
}
