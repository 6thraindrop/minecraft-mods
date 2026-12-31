package cointrade.client;

import cointrade.CoinVillageTrade;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;

public class CoinVillageTradeClient implements ClientModInitializer {
	/** 거래 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. */
	public static final KeyMapping BULK_TRADE = Keys.bulkTrade();

	@Override
	public void onInitializeClient() {
		KeyBindingHelper.registerKeyBinding(BULK_TRADE);
		MenuScreens.register(CoinVillageTrade.WALLET_MENU, WalletScreen::new);
	}
}
