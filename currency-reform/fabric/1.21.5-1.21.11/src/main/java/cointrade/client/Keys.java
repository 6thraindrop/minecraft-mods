package cointrade.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** 키 입력. 1.21.9에서 키 이벤트를 객체로 받게 바뀌면서 함수의 모양이 모두 바뀌어서, 1.21.8까지의 것은 게임 안의 이름으로 부른다. */
public final class Keys {
	public static final String BULK_TRADE = "key.currency_reform.bulk_trade";
	private static final MethodType PRESSED = MethodType.methodType(boolean.class, int.class, int.class, int.class);

	private Keys() {
	}

	static KeyMapping bulkTrade() {
		if (Draw.since("1.21.9")) {
			return new KeyMapping(BULK_TRADE, GLFW.GLFW_KEY_SPACE, KeyMapping.Category.INVENTORY);
		}

		try {
			return KeyMapping.class.getConstructor(String.class, int.class, String.class).newInstance(BULK_TRADE, GLFW.GLFW_KEY_SPACE, "key.categories.inventory");
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** 바닐라 화면의 옛 키 함수를 그대로 부르는 방법. 이 버전에 없는 모양이면 null이다. */
	public static MethodHandle original(final MethodHandles.Lookup lookup, final Class<?> vanilla, final String name) {
		try {
			return lookup.findSpecial(vanilla, name, PRESSED, lookup.lookupClass());
		} catch (NoSuchMethodException newer) {
			return null;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	public static boolean matches(final int key, final int scanCode) {
		return (boolean)old(KeyMapping.class, "method_1417", CoinVillageTradeClient.BULK_TRADE, MethodType.methodType(boolean.class, int.class, int.class), key, scanCode);
	}

	public static boolean matchesMouse(final int button) {
		return (boolean)old(KeyMapping.class, "method_1433", CoinVillageTradeClient.BULK_TRADE, MethodType.methodType(boolean.class, int.class), button);
	}

	public static boolean shift() {
		return isDown("method_74187", "method_25442");
	}

	public static boolean control() {
		return isDown("method_74188", "method_25441");
	}

	private static boolean isDown(final String newer, final String older) {
		try {
			return (boolean)Minecraft.class.getMethod(newer).invoke(Minecraft.getInstance());
		} catch (NoSuchMethodException before) {
			return (boolean)old(Screen.class, older, null, MethodType.methodType(boolean.class));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object old(final Class<?> owner, final String name, final Object self, final MethodType type, final Object... values) {
		try {
			return owner.getMethod(name, type.parameterArray()).invoke(self, values);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
