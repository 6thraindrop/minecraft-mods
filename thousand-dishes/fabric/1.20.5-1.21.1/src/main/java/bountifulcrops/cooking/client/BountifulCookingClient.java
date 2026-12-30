package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookbookItem;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** 요리책, 도구 화면과, 도마와 프라이팬에 올린 재료의 그림을 등록한다. */
public class BountifulCookingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CookbookItem.openScreen = () -> Minecraft.getInstance().setScreen(new CookbookScreen());
		BountifulCooking.MENUS.values().forEach(menu -> MenuScreens.register(menu, MachineScreen::new));
		GameClient.init(BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(BountifulCooking.ID)).toArray(Block[]::new));
	}
}
