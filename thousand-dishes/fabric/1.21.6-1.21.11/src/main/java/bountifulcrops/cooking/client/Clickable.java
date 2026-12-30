package bountifulcrops.cooking.client;

import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;

/** 화면에 놓고 누를 수 있는 것. 누르는 함수의 모양이 버전마다 달라서 바닐라의 위젯을 물려받지 않는다. */
abstract class Clickable implements Renderable, GuiEventListener, NarratableEntry {
	final int x;
	final int y;
	final int width;
	final int height;
	boolean visible = true;
	private boolean focused;

	Clickable(final int x, final int y, final int width, final int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	/** 왼쪽 단추로 눌렀다. 받지 않으면 false다. */
	abstract boolean press(double mouseX, double mouseY);

	private boolean click(final double mouseX, final double mouseY, final int button) {
		return button == 0 && this.isMouseOver(mouseX, mouseY) && this.press(mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		return this.click(event.x(), event.y(), event.button());
	}

	/** 1.21.8까지의 모양. */
	public boolean method_25402(final double mouseX, final double mouseY, final int button) {
		return this.click(mouseX, mouseY, button);
	}

	/** 방향키로 옮겨 다닐 때 게임이 자리를 묻는다. */
	@Override
	public ScreenRectangle getRectangle() {
		return new ScreenRectangle(this.x, this.y, this.width, this.height);
	}

	@Override
	public boolean isMouseOver(final double mouseX, final double mouseY) {
		return this.visible && mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
	}

	@Override
	public void setFocused(final boolean focused) {
		this.focused = focused;
	}

	@Override
	public boolean isFocused() {
		return this.focused;
	}

	@Override
	public NarrationPriority narrationPriority() {
		return this.focused ? NarrationPriority.FOCUSED : NarrationPriority.NONE;
	}
}
