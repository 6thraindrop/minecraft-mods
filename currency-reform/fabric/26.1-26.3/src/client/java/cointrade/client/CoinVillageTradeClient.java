package cointrade.client;

import cointrade.CoinVillageTrade;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;

public class CoinVillageTradeClient implements ClientModInitializer {
	/** 거래 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. 26.3부터 키의 번호가 달라서 이름으로 찾는다. */
	public static final KeyMapping BULK_TRADE = new KeyMapping(
		"key.currency_reform.bulk_trade", InputConstants.getKey("key.keyboard.space").getValue(), KeyMapping.Category.INVENTORY
	);

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(BULK_TRADE);
		MenuScreens.register(CoinVillageTrade.WALLET_MENU, WalletScreen::new);
	}
}
