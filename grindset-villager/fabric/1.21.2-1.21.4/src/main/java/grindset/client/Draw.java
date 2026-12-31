package grindset.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** 버전마다 그리는 방법이 다른 것. */
final class Draw {
	private Draw() {
	}

	static void text(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color, final boolean shadow) {
		graphics.drawString(font, text, x, y, color, shadow);
	}

	static void centered(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color) {
		text(graphics, font, text, x - font.width(text) / 2, y, color, true);
	}

	/** 다른 것을 모두 그린 뒤에 그린다. */
	static void tooltip(final GuiGraphics graphics, final Font font, final List<Component> lines, final int mouseX, final int mouseY) {
		Minecraft.getInstance().screen.setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList());
	}
}
