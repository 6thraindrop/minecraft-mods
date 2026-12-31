package lightpath.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** What is drawn differently from version to version. */
public final class Draw {
	/** Until 1.20.1 all tabs are in one picture, since then every one has its own. */
	private static final ResourceLocation TABS = new ResourceLocation("textures/gui/advancements/tabs.png");

	private Draw() {
	}

	/** The top left corner of a picture of 256 x 256. */
	public static void window(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final int width, final int height) {
		graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, 256, 256);
	}

	/** One of the tabs on the left edge of the advancements window. */
	static void tab(final GuiGraphics graphics, final int x, final int y, final boolean first, final boolean selected) {
		String name = "textures/gui/sprites/advancements/tab_left_" + (first ? "top" : "middle") + (selected ? "_selected" : "") + ".png";
		ResourceLocation own = new ResourceLocation(name);
		if (Minecraft.getInstance().getResourceManager().getResource(own).isPresent()) {
			graphics.blit(own, x, y, 0.0F, 0.0F, TabButton.WIDTH, TabButton.HEIGHT, TabButton.WIDTH, TabButton.HEIGHT);
		} else {
			graphics.blit(TABS, x, y, first ? 0.0F : 32.0F, selected ? 92.0F : 64.0F, TabButton.WIDTH, TabButton.HEIGHT, 256, 256);
		}
	}

	static void scrollbar(final GuiGraphics graphics, final int x, final int y, final int width, final int height, final int scrollerY, final int scrollerHeight) {
		graphics.fill(x, y, x + width, y + height, 0xFF000000);
		graphics.fill(x, scrollerY, x + width, scrollerY + scrollerHeight, 0xFF808080);
		graphics.fill(x, scrollerY, x + width - 1, scrollerY + scrollerHeight - 1, 0xFFC0C0C0);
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
