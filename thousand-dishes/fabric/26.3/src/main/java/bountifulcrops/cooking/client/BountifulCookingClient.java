package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookbookItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

/** 요리책, 도구 화면과, 도마와 프라이팬에 올린 재료의 그림을 등록한다. */
public class BountifulCookingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CookbookItem.openScreen = () -> Minecraft.getInstance().gui.setScreen(new CookbookScreen());
		BountifulCooking.MENUS.values().forEach(menu -> MenuScreens.register(menu, MachineScreen::new));
		BlockEntityRendererRegistry.register(BountifulCooking.HAND_TOOL_ENTITY, HandToolRenderer::new);
	}
}
