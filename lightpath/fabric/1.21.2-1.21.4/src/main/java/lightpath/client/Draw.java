package lightpath.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** What is drawn differently from version to version. */
public final class Draw {
	private Draw() {
	}

	/** The top left corner of a picture of 256 x 256. */
	public static void window(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final int width, final int height) {
		graphics.blit(RenderType::guiTextured, texture, x, y, 0.0F, 0.0F, width, height, 256, 256);
	}

	private static void sprite(final GuiGraphics graphics, final String name, final int x, final int y, final int width, final int height) {
		graphics.blitSprite(RenderType::guiTextured, ResourceLocation.withDefaultNamespace(name), x, y, width, height);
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
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public static void wrappedText(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int width, final int color) {
		int top = y;
		for (FormattedCharSequence line : font.split(text, width)) {
			graphics.drawString(font, line, x, top, color, true);
			top += font.lineHeight;
		}
	}

	/** Drawn after everything else. */
	static void tooltip(final GuiGraphics graphics, final Font font, final List<Component> lines, final int mouseX, final int mouseY) {
		Minecraft.getInstance().screen.setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList());
	}
}
