package bountifulcrops.cooking.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** 줄이 많으면 오른쪽에 막대가 생기는 목록. */
abstract class ScrollList extends Clickable {
	private static final int BACKGROUND = 0xFF2A2A2A;
	private static final int BAR_WIDTH = 6;
	private static final int BAR_BACKGROUND = 0xFF000000;
	private static final int BAR = 0xFF808080;
	private static final int BAR_LIGHT = 0xFFC0C0C0;
	private final int rowHeight;
	private double scroll;
	private boolean dragging;

	ScrollList(final int x, final int y, final int width, final int height, final int rowHeight) {
		super(x, y, width, height);
		this.rowHeight = rowHeight;
	}

	/** 줄의 수. */
	abstract int rows();

	abstract void renderRow(GuiGraphics graphics, Font font, int row, int top, boolean hovered);

	abstract void clickRow(int row);

	int right() {
		return this.x + this.width;
	}

	int bottom() {
		return this.y + this.height;
	}

	private int maxScroll() {
		return Math.max(0, this.rows() * this.rowHeight - this.height);
	}

	int rowRight() {
		return this.maxScroll() > 0 ? this.right() - BAR_WIDTH - 2 : this.right();
	}

	void setScroll(final double wanted) {
		this.scroll = Mth.clamp(wanted, 0.0, this.maxScroll());
	}

	/** 줄의 수가 바뀌면 끝을 넘지 않게 한다. */
	void refreshScroll() {
		this.setScroll(this.scroll);
	}

	/** 마우스가 가리키는 줄. 없으면 -1이다. */
	int rowAt(final double mouseX, final double mouseY) {
		int row = (int)((mouseY - this.y + (int)this.scroll) / this.rowHeight);
		return this.isMouseOver(mouseX, mouseY) && mouseX < this.rowRight() && row < this.rows() ? row : -1;
	}

	private int barHeight() {
		return Mth.clamp(this.height * this.height / (this.rows() * this.rowHeight), 32, this.height - 8);
	}

	@Override
	boolean press(final double mouseX, final double mouseY) {
		this.dragging = this.maxScroll() > 0 && mouseX >= this.right() - BAR_WIDTH;
		int row = this.rowAt(mouseX, mouseY);
		if (!this.dragging && row >= 0) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
			this.clickRow(row);
		}
		return true;
	}

	/** 휠을 굴렸다. */
	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double amount) {
		return this.method_25401(mouseX, mouseY, 0.0, amount);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_25401(final double mouseX, final double mouseY, final double sideways, final double amount) {
		if (!this.visible) {
			return false;
		}
		this.setScroll(this.scroll - amount * this.rowHeight / 2.0);
		return true;
	}

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		if (!this.visible) {
			this.dragging = false;
			return;
		}
		Minecraft client = Minecraft.getInstance();
		// 끌고 있는지는 화면마다 전하는 방법이 달라서 마우스 단추를 직접 본다
		this.dragging &= client.mouseHandler.isLeftPressed();
		if (this.dragging) {
			this.setScroll((mouseY - this.y - this.barHeight() / 2.0) * this.maxScroll() / (this.height - this.barHeight()));
		}
		graphics.fill(this.x, this.y, this.right(), this.bottom(), BACKGROUND);
		graphics.enableScissor(this.x, this.y, this.rowRight(), this.bottom());
		int hovered = this.dragging ? -1 : this.rowAt(mouseX, mouseY);
		for (int row = (int)this.scroll / this.rowHeight; row < this.rows(); row++) {
			int top = this.y + row * this.rowHeight - (int)this.scroll;
			if (top >= this.bottom()) {
				break;
			}
			this.renderRow(graphics, client.font, row, top, row == hovered);
		}
		graphics.disableScissor();
		if (this.maxScroll() > 0) {
			int left = this.right() - BAR_WIDTH;
			int top = this.y + (int)(this.scroll * (this.height - this.barHeight()) / this.maxScroll());
			graphics.fill(left, this.y, this.right(), this.bottom(), BAR_BACKGROUND);
			graphics.fill(left, top, this.right(), top + this.barHeight(), BAR);
			graphics.fill(left, top, this.right() - 1, top + this.barHeight() - 1, BAR_LIGHT);
		}
	}
}
