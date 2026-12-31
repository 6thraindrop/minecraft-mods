package grindset.client;

import grindset.auto.AutoTraderContent;
import grindset.registry.RegistryContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;

public class GrindsetVillagerClient implements ClientModInitializer {
	/** 등록소 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. */
	public static final KeyMapping TRADE_ALL = Keys.tradeAll();

	@Override
	public void onInitializeClient() {
		KeyBindingHelper.registerKeyBinding(TRADE_ALL);
		MenuScreens.register(RegistryContent.MENU, RegistryScreen::new);
		MenuScreens.register(AutoTraderContent.MENU, AutoTraderScreen::new);
		ClientNetwork.init();
	}
}
