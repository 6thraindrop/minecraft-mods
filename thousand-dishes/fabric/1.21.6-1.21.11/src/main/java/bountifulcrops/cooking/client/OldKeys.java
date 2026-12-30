package bountifulcrops.cooking.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 1.21.8까지의 키 입력. 1.21.9에서 키 이벤트를 객체로 받게 바뀌면서 함수의 모양이 모두 바뀌었다. */
final class OldKeys {
	static final MethodType PRESSED = MethodType.methodType(boolean.class, int.class, int.class, int.class);

	private OldKeys() {
	}

	/** 바닐라 클래스의 keyPressed를 그대로 부르는 방법. 이 버전에 없으면 null이다. */
	static MethodHandle original(final MethodHandles.Lookup lookup, final Class<?> vanilla) {
		try {
			return lookup.findSpecial(vanilla, "method_25404", PRESSED, lookup.lookupClass());
		} catch (NoSuchMethodException newer) {
			return null;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	static boolean matches(final KeyMapping mapping, final int key, final int scanCode) {
		return (boolean)call(KeyMapping.class, "method_1417", mapping, MethodType.methodType(boolean.class, int.class, int.class), key, scanCode);
	}

	static boolean shift() {
		try {
			return (boolean)MethodHandles.lookup().findVirtual(Minecraft.class, "method_74187", MethodType.methodType(boolean.class)).invoke(Minecraft.getInstance());
		} catch (NoSuchMethodException older) {
			return (boolean)call(Screen.class, "method_25442", null, MethodType.methodType(boolean.class));
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object call(final Class<?> owner, final String name, final Object self, final MethodType type, final Object... values) {
		try {
			return owner.getMethod(name, type.parameterArray()).invoke(self, values);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
