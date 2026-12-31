package grindset.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** 키 입력. */
public final class Keys {
	public static final String TRADE_ALL = "key.grindset_villager.trade_all";

	private Keys() {
	}

	static KeyMapping tradeAll() {
		return new KeyMapping(TRADE_ALL, GLFW.GLFW_KEY_SPACE, KeyMapping.CATEGORY_INVENTORY);
	}

	public static boolean matches(final int key, final int scanCode) {
		return GrindsetVillagerClient.TRADE_ALL.matches(key, scanCode);
	}

	public static boolean matchesMouse(final int button) {
		return GrindsetVillagerClient.TRADE_ALL.matchesMouse(button);
	}

	public static boolean shift() {
		return Screen.hasShiftDown();
	}

	public static boolean control() {
		return Screen.hasControlDown();
	}
}
