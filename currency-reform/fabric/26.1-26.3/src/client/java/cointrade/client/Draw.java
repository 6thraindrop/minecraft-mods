package cointrade.client;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** 26.1부터 26.3까지 같은 방법으로 그린다. 그리는 방법을 나타내는 클래스가 26.3에서 다른 패키지로 옮겨져서 함수를 이름으로 찾는다. */
final class Draw {
	private static final Object TEXTURED = textured();
	private static final Method IMAGE = method("blit", 10);

	private Draw() {
	}

	/** 가로세로 256픽셀인 그림의 일부를 그린다. */
	static void image(final GuiGraphicsExtractor graphics, final Identifier picture, final int x, final int y, final float u, final float v, final int width, final int height) {
		call(IMAGE, graphics, TEXTURED, picture, x, y, u, v, width, height, 256, 256);
	}

	private static Object textured() {
		try {
			return RenderPipelines.class.getField("GUI_TEXTURED").get(null);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(exception);
		}
	}

	/** 인자의 개수가 같은 함수는 두 번째 인자로 구별한다. */
	private static Method method(final String name, final int parameters) {
		return Stream.of(GuiGraphicsExtractor.class.getMethods())
			.filter(method -> method.getName().equals(name) && method.getParameterCount() == parameters && method.getParameterTypes()[1] == Identifier.class)
			.findFirst()
			.orElseThrow();
	}

	private static void call(final Method method, final GuiGraphicsExtractor graphics, final Object... values) {
		try {
			method.invoke(graphics, values);
		} catch (IllegalAccessException | InvocationTargetException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
