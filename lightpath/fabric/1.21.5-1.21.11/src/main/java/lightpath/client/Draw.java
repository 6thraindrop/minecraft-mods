package lightpath.client;

import java.util.List;
import java.util.function.Function;
import lightpath.Game;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** What is drawn differently from version to version. */
public final class Draw {
	/** Until 1.21.5 a picture is drawn with a RenderType instead of a pipeline, and writing text returns something. */
	private static final boolean PIPELINES = Game.since("1.21.6");
	private static final Function<Identifier, Object> GUI_TEXTURED = texture -> Game.call(RenderType.class, "method_62277", null, texture);

	private Draw() {
	}

	/** The top left corner of a picture of 256 x 256. */
	public static void window(final GuiGraphics graphics, final Identifier texture, final int x, final int y, final int width, final int height) {
		if (PIPELINES) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, 256, 256);
		} else {
			Game.call(GuiGraphics.class, "method_25290", graphics, GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, 256, 256);
		}
	}

	private static void sprite(final GuiGraphics graphics, final String name, final int x, final int y, final int width, final int height) {
		Identifier sprite = Identifier.withDefaultNamespace(name);
		if (PIPELINES) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
		} else {
			Game.call(GuiGraphics.class, "method_52706", graphics, GUI_TEXTURED, sprite, x, y, width, height);
		}
	}

	/** One of the tabs on the left edge of the advancements window. */
	static void tab(final GuiGraphics graphics, final int x, final int y, final boolean first, final boolean selected) {
		String name = first ? "advancements/tab_left_top" : "advancements/tab_left_middle";
		sprite(graphics, selected ? name + "_selected" : name, x, y, TabButton.WIDTH, TabButton.HEIGHT);
	}

	static void scrollbar(final GuiGraphics graphics, final int x, final int y, final int width, final int height, final int scrollerY, final int scrollerHeight) {
		sprite(graphics, "widget/scroller_background", x, y, width, height);
		sprite(graphics, "widget/scroller", x, scrollerY, width, scrollerHeight);
	}

	public static void text(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color, final boolean shadow) {
		if (PIPELINES) {
			graphics.drawString(font, text, x, y, color, shadow);
		} else {
			Game.call(GuiGraphics.class, "method_51439", graphics, font, text, x, y, color, shadow);
		}
	}

	public static void wrappedText(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int width, final int color) {
		int top = y;
		for (FormattedCharSequence line : font.split(text, width)) {
			if (PIPELINES) {
				graphics.drawString(font, line, x, top, color, true);
			} else {
				Game.call(GuiGraphics.class, "method_51430", graphics, font, line, x, top, color, true);
			}

			top += font.lineHeight;
		}
	}

	static void tooltip(final GuiGraphics graphics, final Font font, final List<Component> lines, final int mouseX, final int mouseY) {
		graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
	}
}
