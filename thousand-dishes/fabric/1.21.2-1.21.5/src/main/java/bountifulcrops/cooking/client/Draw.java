package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** 화면에 그리는 방법 가운데 버전마다 다른 것. */
final class Draw {
	private Draw() {
	}

	/** {@code textures/gui/sprites}에 있는 그림에서 (u, v)부터 그 크기만큼 그린다. */
	static void icon(final GuiGraphics graphics, final String name, final int x, final int y, final int u, final int v, final int width, final int height, final int fullWidth, final int fullHeight) {
		graphics.blit(RenderType::guiTextured, BountifulCooking.id("textures/gui/sprites/" + name + ".png"), x, y, u, v, width, height, fullWidth, fullHeight);
	}

	/** 마우스 옆에 뜨는 설명. 다른 것을 다 그린 뒤에 나온다. */
	static void tooltip(final GuiGraphics graphics, final Font font, final List<Component> lines, final int mouseX, final int mouseY) {
		Minecraft.getInstance().screen.setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList());
	}

	/** 너비에 맞춰 줄을 나누어 쓴다. */
	static void wrapped(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int width, final int color) {
		int top = y;
		for (FormattedCharSequence line : font.split(text, width)) {
			graphics.drawString(font, line, x, top, color, false);
			top += font.lineHeight;
		}
	}
}
