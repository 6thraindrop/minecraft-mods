package bountifulcrops.cooking.client;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;

/** 요리책에서 어느 나라 요리를 볼지 고르는 목록. */
class CountryList extends AbstractScrollArea {
	private static final int ROW_HEIGHT = 14;
	private static final int BACKGROUND = 0xFF2A2A2A;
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
		super(x, y, width, height, Panel.text("countries"), AbstractScrollArea.defaultSettings(ROW_HEIGHT));
		this.rows = rows;
		this.chosen = chosen;
	}

	void select(final String country) {
		this.selected = country;
	}

	@Override
	protected int contentHeight() {
		return this.rows.size() * ROW_HEIGHT;
	}

	private int rowRight() {
		return this.scrollable() ? this.scrollBarX() - 2 : this.getRight();
	}

	private int rowAt(final double x, final double y) {
		int index = (int)((y - this.getY() + (int)this.scrollAmount()) / ROW_HEIGHT);
		return x >= this.getX() && x < this.rowRight() && y >= this.getY() && y < this.getBottom() && index < this.rows.size() ? index : -1;
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		Font font = Minecraft.getInstance().font;
		int hovered = this.isHovered() ? this.rowAt(mouseX, mouseY) : -1;
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), BACKGROUND);
		graphics.enableScissor(this.getX(), this.getY(), this.rowRight(), this.getBottom());
		for (int i = 0; i < this.rows.size(); i++) {
			Row row = this.rows.get(i);
			int top = this.getY() + i * ROW_HEIGHT - (int)this.scrollAmount();
			graphics.fill(this.getX(), top, this.rowRight(), top + ROW_HEIGHT - 1, row.country().equals(this.selected) ? ROW_SELECTED : i == hovered ? ROW_HIGHLIGHT : ROW);
			graphics.text(font, Panel.country(row.country()), this.getX() + 4, top + 3, TEXT, false);
			String dishes = Long.toString(row.dishes());
			graphics.text(font, dishes, this.rowRight() - 4 - font.width(dishes), top + 3, COUNT_TEXT, false);
		}
		graphics.disableScissor();
		this.extractScrollbar(graphics, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (!this.isActive() || !this.isMouseOver(event.x(), event.y())) {
			return false;
		}
		int row = this.rowAt(event.x(), event.y());
		if (!this.updateScrolling(event) && row >= 0 && this.isValidClickButton(event.buttonInfo())) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.chosen.accept(this.rows.get(row).country());
		}
		return true;
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.getMessage());
		output.add(NarratedElementType.POSITION, Panel.country(this.selected));
	}
}
