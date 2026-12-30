package bountifulcrops.cooking.client;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;

/** 요리책에서 어느 나라 요리를 볼지 고르는 목록. */
class CountryList extends ScrollList {
	private static final int ROW_HEIGHT = 14;
	private static final int ROW = 0xFF3C3C3C;
	private static final int ROW_HIGHLIGHT = 0xFF5C6670;
	private static final int ROW_SELECTED = 0xFF3F6B46;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int COUNT_TEXT = 0xFFB0B0B0;
	private final List<Row> rows;
	private final Consumer<String> chosen;
	private String selected = Dish.ALL;

	/** @param dishes 지금 깔린 모드로 만들 수 있는 그 나라 요리의 수 */
	record Row(String country, long dishes) {
	}

	CountryList(final int x, final int y, final int width, final int height, final List<Row> rows, final Consumer<String> chosen) {
		super(x, y, width, height, ROW_HEIGHT);
		this.rows = rows;
		this.chosen = chosen;
	}

	void select(final String country) {
		this.selected = country;
	}

	@Override
	int rows() {
		return this.rows.size();
	}

	@Override
	void renderRow(final GuiGraphics graphics, final Font font, final int index, final int top, final boolean hovered) {
		Row row = this.rows.get(index);
		graphics.fill(this.x, top, this.rowRight(), top + ROW_HEIGHT - 1, row.country().equals(this.selected) ? ROW_SELECTED : hovered ? ROW_HIGHLIGHT : ROW);
		graphics.drawString(font, Panel.country(row.country()), this.x + 4, top + 3, TEXT, false);
		String dishes = Long.toString(row.dishes());
		graphics.drawString(font, dishes, this.rowRight() - 4 - font.width(dishes), top + 3, COUNT_TEXT, false);
	}

	@Override
	void clickRow(final int row) {
		this.chosen.accept(this.rows.get(row).country());
	}

	@Override
	public void updateNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, Panel.text("countries"));
		output.add(NarratedElementType.POSITION, Panel.country(this.selected));
	}
}
