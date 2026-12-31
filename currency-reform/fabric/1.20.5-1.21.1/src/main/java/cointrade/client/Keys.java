package cointrade.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** 키 입력. */
public final class Keys {
	public static final String BULK_TRADE = "key.currency_reform.bulk_trade";

	private Keys() {
	}

	static KeyMapping bulkTrade() {
		return new KeyMapping(BULK_TRADE, GLFW.GLFW_KEY_SPACE, KeyMapping.CATEGORY_INVENTORY);
	}

	public static boolean matches(final int key, final int scanCode) {
		return CoinVillageTradeClient.BULK_TRADE.matches(key, scanCode);
	}

	public static boolean matchesMouse(final int button) {
		return CoinVillageTradeClient.BULK_TRADE.matchesMouse(button);
	}

	public static boolean shift() {
		return Screen.hasShiftDown();
	}

	public static boolean control() {
		return Screen.hasControlDown();
	}
}
