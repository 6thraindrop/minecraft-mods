package lightpath.client;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.stream.Stream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;

/** Draws the same way from 26.1 to 26.3. The class that says how to draw moved to another package in 26.3, so the methods are looked up by name. */
public final class Draw {
	private static final Object TEXTURED = textured();
	private static final Method IMAGE = method("blit", 10);
	private static final Method SPRITE = method("blitSprite", 6);
	private static final Method WRAPPED = Stream.of(GuiGraphicsExtractor.class.getMethods())
		.filter(method -> method.getName().equals("textWithWordWrap") && method.getParameterCount() == 6)
		.findFirst()
		.orElseThrow();

	private Draw() {
	}

	/** Draws a part of a 256 pixels wide picture. */
	public static void image(final GuiGraphicsExtractor graphics, final Identifier picture, final int x, final int y, final float u, final float v, final int width, final int height) {
		call(IMAGE, graphics, TEXTURED, picture, x, y, u, v, width, height, 256, 256);
	}

	public static void sprite(final GuiGraphicsExtractor graphics, final Identifier sprite, final int x, final int y, final int width, final int height) {
		call(SPRITE, graphics, TEXTURED, sprite, x, y, width, height);
	}

	public static void wrapped(final GuiGraphicsExtractor graphics, final Font font, final FormattedText text, final int x, final int y, final int width, final int color) {
		call(WRAPPED, graphics, font, text, x, y, width, color);
	}

	private static Object textured() {
		try {
			return RenderPipelines.class.getField("GUI_TEXTURED").get(null);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(exception);
		}
	}

	/** The first parameter tells apart the methods with the same number of parameters. */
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
