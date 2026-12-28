package coppercircuits.client;

import coppercircuits.meter.CircuitReport;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** 회로 측정기의 정보 창. 위에는 우클릭한 곳, 아래에는 이어진 전선과 기기가 나온다. */
public class MeterScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFB4B4B4;
	private static final int RED = 0xFFFF5A4D;
	private static final int PANEL = 0x90000000;
	private static final int LINE = 10;
	private static final int PADDING = 4;
	private static final int ICON = 22;
	private static final int TOP = 8;
	private final CircuitReport report;
	private Text clicked;
	private int hintY;

	public MeterScreen(final CircuitReport report) {
		super(Component.translatable("item.useful_copper_easy_redstone.circuit_meter"));
		this.report = report;
	}

	/** 폭에 맞춰 줄을 나눈 한 항목. */
	private record Text(CircuitReport.Entry entry, Component distance, int width, List<FormattedCharSequence> title, List<FormattedCharSequence> lines) {
		static Text of(final Font font, final CircuitReport.Entry entry, final int width) {
			Component distance = entry.distance() == 0
				? Component.translatable("meter.useful_copper_easy_redstone.here")
				: Component.translatable("meter.useful_copper_easy_redstone.distance", entry.distance());
			List<FormattedCharSequence> title = font.split(entry.title(), width - ICON - PADDING * 4 - font.width(distance));
			List<FormattedCharSequence> lines = new ArrayList<>();
			entry.lines().forEach(line -> lines.addAll(font.split(line, width - ICON - PADDING * 2)));
			return new Text(entry, distance, width, title, lines);
		}

		int height() {
			return PADDING * 2 + LINE * (this.title.size() + this.lines.size());
		}

		void draw(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y) {
			graphics.fakeItem(this.entry.icon(), x + PADDING - 1, y + PADDING);
			graphics.text(font, this.distance, x + this.width - PADDING - font.width(this.distance), y + PADDING, GRAY);
			int lineY = y + PADDING;
			for (FormattedCharSequence line : this.title) {
				graphics.text(font, line, x + PADDING + ICON, lineY, this.entry.broken() ? RED : WHITE);
				lineY += LINE;
			}

			for (FormattedCharSequence line : this.lines) {
				graphics.text(font, line, x + PADDING + ICON, lineY, this.entry.broken() ? RED : GRAY);
				lineY += LINE;
			}
		}
	}

	private int panelWidth() {
		return Math.min(340, this.width - 24);
	}

	private int panelLeft() {
		return (this.width - this.panelWidth()) / 2;
	}

	@Override
	protected void init() {
		this.clicked = Text.of(this.font, this.report.clicked(), this.panelWidth());
		this.hintY = TOP + this.clicked.height() + 5;
		int listTop = this.hintY + 13;
		int bottom = this.height - 28;
		this.addRenderableWidget(new Entries(this.minecraft, this.width, Math.max(30, bottom - listTop), listTop));
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 60, this.height - 24, 120, 20).build());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int left = this.panelLeft();
		graphics.fill(left, TOP, left + this.panelWidth(), TOP + this.clicked.height(), PANEL);
		this.clicked.draw(graphics, this.font, left, TOP);
		String key = this.report.entries().isEmpty() ? "nothing_linked" : this.report.partial() ? "list_hint_partial" : "list_hint";
		graphics.centeredText(this.font, Component.translatable("meter.useful_copper_easy_redstone." + key), this.width / 2, this.hintY, GRAY);
	}

	private void choose(final CircuitReport.Entry entry) {
		Highlight.show(this.minecraft.level, entry);
		this.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private class Entries extends ObjectSelectionList<Row> {
		Entries(final Minecraft minecraft, final int width, final int height, final int y) {
			super(minecraft, width, height, y, 40);
			for (CircuitReport.Entry entry : MeterScreen.this.report.entries()) {
				Text text = Text.of(MeterScreen.this.font, entry, this.getRowWidth());
				this.addEntry(new Row(text), text.height());
			}
		}

		@Override
		public int getRowWidth() {
			return MeterScreen.this.panelWidth();
		}

		@Override
		protected int scrollBarX() {
			return MeterScreen.this.panelLeft() + MeterScreen.this.panelWidth() + 2;
		}
	}

	private class Row extends ObjectSelectionList.Entry<Row> {
		private final Text text;

		Row(final Text text) {
			this.text = text;
		}

		@Override
		public Component getNarration() {
			return this.text.entry().title();
		}

		@Override
		public void extractContent(final GuiGraphicsExtractor graphics, final boolean hovered) {
			this.text.draw(graphics, MeterScreen.this.font, this.getX(), this.getY());
			if (hovered && !this.text.entry().details().isEmpty()) {
				// 이 항목을 가리지 않게 바로 아래에 띄운다
				graphics.setComponentTooltipForNextFrame(MeterScreen.this.font, this.text.entry().details(), this.getX() + 14, this.getY() + this.getHeight() + 17);
			}
		}

		@Override
		public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
			if (!event.isLeftMouse()) {
				return false;
			}

			MeterScreen.this.choose(this.text.entry());
			return true;
		}

		@Override
		public boolean keyPressed(final KeyEvent event) {
			if (event.isSelection()) {
				MeterScreen.this.choose(this.text.entry());
				return true;
			}

			return super.keyPressed(event);
		}
	}
}
