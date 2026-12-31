package grindset.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** 클릭하는 것. */
abstract class Control extends AbstractWidget {
	Control(final int x, final int y, final int width, final int height, final Component message) {
		super(x, y, width, height, message);
	}

	/** 마우스 왼쪽 버튼으로 눌렀다. */
	abstract void press(double x, double y);

	/** 키를 썼으면 참. */
	abstract boolean type(int key);

	private boolean click(final double x, final double y, final int button) {
		if (!this.isActive() || button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !this.isMouseOver(x, y)) {
			return false;
		}

		this.press(x, y);
		return true;
	}

	@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return this.click(x, y, button);
	}

	@Override
	public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
		return this.isActive() && this.type(key);
	}
}
