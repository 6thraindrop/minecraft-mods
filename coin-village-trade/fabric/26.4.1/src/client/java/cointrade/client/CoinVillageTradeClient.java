package cointrade.client;

import cointrade.CoinVillageTrade;
import cointrade.WalletMenu;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class CoinVillageTradeClient implements ClientModInitializer {
	/** 거래 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. */
	public static final KeyMapping BULK_TRADE = new KeyMapping(
		"key.coin_village_trade.bulk_trade", InputConstants.KEY_SPACE, KeyMapping.Category.INVENTORY
	);

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(BULK_TRADE, KeyMappingContext.forScreen(MerchantScreen.class));
		MenuScreens.ScreenConstructor<WalletMenu, WalletScreen> factory = WalletScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, CoinVillageTrade.id("wallet")), factory);
	}
}
