package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookbookItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;

/** 요리책, 도구 화면과, 도마와 프라이팬에 올린 재료의 그림을 등록한다. */
public class BountifulCookingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CookbookItem.openScreen = () -> open(Minecraft.getInstance(), new CookbookScreen());
		BountifulCooking.MENUS.values().forEach(menu -> MenuScreens.register(menu, MachineScreen::new));
		BlockEntityRendererRegistry.register(BountifulCooking.HAND_TOOL_ENTITY, HandToolRenderer::new);
	}

	/** 26.1에서는 이 함수가 클라이언트에 바로 있다. */
	private static void open(final Minecraft client, final Screen screen) {
		try {
			client.gui.setScreen(screen);
		} catch (NoSuchMethodError before) {
			try {
				Minecraft.class.getMethod("setScreen", Screen.class).invoke(client, screen);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
