package statusbars.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** The parts of the game that have moved between 26.1 and 26.4. They are looked up by name, so one file works on all of them. */
final class GameParts {
	/** Before 26.2 the health and food were in Gui itself. */
	private static final Field HUD = Arrays.stream(Gui.class.getFields()).filter(field -> field.getName().equals("hud")).findAny().orElse(null);
	private static final Field DISPLAY_HEALTH = hudField("displayHealth");
	private static final Field HEALTH_BLINK_TIME = hudField("healthBlinkTime");
	private static final Field TICK_COUNT = hudField("tickCount");
	private static final Method BLIT_SPRITE = Arrays.stream(GuiGraphicsExtractor.class.getMethods())
		.filter(method -> method.getName().equals("blitSprite") && method.getParameterCount() == 6 && method.getParameterTypes()[1] == Identifier.class)
		.findAny().orElseThrow();
	private static final Object PIPELINE = pipeline(BLIT_SPRITE.getParameterTypes()[0]);

	private GameParts() {
	}

	/** Health before the latest hit, kept for about a second. */
	static int displayHealth() {
		return (int)get(DISPLAY_HEALTH, hud());
	}

	static long healthBlinkTicks() {
		return (long)get(HEALTH_BLINK_TIME, hud()) - (int)get(TICK_COUNT, hud());
	}

	static void blitSprite(final GuiGraphicsExtractor graphics, final Identifier sprite, final int x, final int y, final int width, final int height) {
		try {
			BLIT_SPRITE.invoke(graphics, PIPELINE, sprite, x, y, width, height);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object hud() {
		Gui gui = Minecraft.getInstance().gui;
		return HUD == null ? gui : get(HUD, gui);
	}

	private static Field hudField(final String name) {
		try {
			Field field = (HUD == null ? Gui.class : HUD.getType()).getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Since 26.4 the pipelines for the screen are in a class of their own. */
	private static Object pipeline(final Class<?> type) {
		try {
			return type.getSimpleName().equals("GuiPipeline")
				? type.getField("TEXTURED").get(null)
				: Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object get(final Field field, final Object owner) {
		try {
			return field.get(owner);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
