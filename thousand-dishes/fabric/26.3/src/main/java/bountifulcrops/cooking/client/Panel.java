package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** 도구 화면과 요리책이 함께 쓰는 바탕. */
final class Panel {
	static final int TEXT = 0xFF404040;
	static final int SLOT = 0xFF8B8B8B;
	static final int SLOT_DARK = 0xFF373737;
	private static final int FACE = 0xFFC6C6C6;
	private static final int LIGHT = 0xFFFFFFFF;
	private static final int DARK = 0xFF555555;
	private static final int BORDER = 0xFF000000;
	private static final int COVER = 0xFF8C3426;
	private static final int COVER_LIGHT = 0xFFB4503C;
	private static final int PAPER = 0xFFF2E8CC;
	private static final int PAPER_SHADE = 0xFFE2D4B0;
	private static final int PAPER_EDGE = 0xFFB8A47C;

	private Panel() {
	}

	static void frame(final GuiGraphicsExtractor graphics, final int left, final int top, final int width, final int height) {
		int right = left + width;
		int bottom = top + height;
		graphics.fill(left - 1, top - 1, right + 1, bottom + 1, BORDER);
		graphics.fill(left, top, right, bottom, DARK);
		graphics.fill(left, top, right - 2, bottom - 2, LIGHT);
		graphics.fill(left + 2, top + 2, right - 2, bottom - 2, FACE);
	}

	/** 가죽 표지 안에 두 쪽이 펼쳐진 책. */
	static void book(final GuiGraphicsExtractor graphics, final int left, final int top, final int width, final int height, final int middle) {
		int right = left + width;
		int bottom = top + height;
		graphics.fill(left - 5, top - 5, right + 5, bottom + 5, BORDER);
		graphics.fill(left - 4, top - 4, right + 4, bottom + 4, COVER);
		graphics.fill(left - 4, top - 4, right + 4, top - 3, COVER_LIGHT);
		graphics.fill(left - 4, top - 4, left - 3, bottom + 4, COVER_LIGHT);
		graphics.fill(left - 1, top - 1, right + 1, bottom + 1, PAPER_EDGE);
		graphics.fill(left, top, right, bottom, PAPER);
		// 책이 접히는 가운데는 그늘진다
		graphics.fill(middle - 3, top, middle + 3, bottom, PAPER_SHADE);
		graphics.fill(middle, top, middle + 1, bottom, PAPER_EDGE);
	}

	static void slot(final GuiGraphicsExtractor graphics, final int x, final int y) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, LIGHT);
		graphics.fill(x - 1, y - 1, x + 16, y + 16, SLOT_DARK);
		graphics.fill(x, y, x + 16, y + 16, SLOT);
	}

	static Component country(final String country) {
		return text("country." + country);
	}

	static Component text(final String name, final Object... values) {
		return Component.translatable("gui." + BountifulCooking.ID + "." + name, values);
	}
}
