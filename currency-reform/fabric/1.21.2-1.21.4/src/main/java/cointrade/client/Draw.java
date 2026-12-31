package cointrade.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** 버전마다 그리는 방법이 다른 것. */
final class Draw {
	private Draw() {
	}

	/** 가로세로 256픽셀인 그림의 일부를 그린다. */
	static void image(final GuiGraphics graphics, final ResourceLocation picture, final int x, final int y, final float u, final float v, final int width, final int height) {
		graphics.blit(RenderType::guiTextured, picture, x, y, u, v, width, height, 256, 256);
	}

	static void text(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color, final boolean shadow) {
		graphics.drawString(font, text, x, y, color, shadow);
	}
}
