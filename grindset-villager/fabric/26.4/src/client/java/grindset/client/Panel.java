package grindset.client;

import grindset.money.Money;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;

/** 등록소와 자동 거래기 화면이 함께 쓰는 바탕. */
final class Panel {
	static final int TEXT_COLOR = 0xFF404040;
	static final int EMPTY_TEXT_COLOR = 0xFFB0B0B0;
	private static final int FACE = 0xFFC6C6C6;
	private static final int LIGHT = 0xFFFFFFFF;
	private static final int DARK = 0xFF555555;
	private static final int BORDER = 0xFF000000;
	private static final int SLOT = 0xFF8B8B8B;
	private static final int SLOT_DARK = 0xFF373737;

	private Panel() {
	}

	static void extract(final GuiGraphicsExtractor graphics, final int left, final int top, final int width, final int height, final List<Slot> slots) {
		int right = left + width;
		int bottom = top + height;
		graphics.fill(left - 1, top - 1, right + 1, bottom + 1, BORDER);
		graphics.fill(left, top, right, bottom, DARK);
		graphics.fill(left, top, right - 2, bottom - 2, LIGHT);
		graphics.fill(left + 2, top + 2, right - 2, bottom - 2, FACE);
		for (Slot slot : slots) {
			int x = left + slot.x;
			int y = top + slot.y;
			graphics.fill(x - 1, y - 1, x + 17, y + 17, LIGHT);
			graphics.fill(x - 1, y - 1, x + 16, y + 16, SLOT_DARK);
			graphics.fill(x, y, x + 16, y + 16, SLOT);
		}
	}

	/** 돈의 단위를 한 줄에 하나씩, 비싼 것부터 보여 준다. */
	static void extractMoney(final GuiGraphicsExtractor graphics, final Font font, final long money, final int x, final int top) {
		List<Money.Unit> units = Money.get().units();
		for (int i = 0; i < units.size(); i++) {
			int y = top + i * 18;
			graphics.fakeItem(units.get(i).stack(1), x, y);
			graphics.text(font, Long.toString(Money.get().countIn(money, i)), x + 18, y + 4, TEXT_COLOR, false);
		}
	}
}
