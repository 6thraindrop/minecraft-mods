package lightpath.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Something to click. */
abstract class Control extends AbstractWidget {
	Control(final int x, final int y, final int width, final int height, final Component message) {
		super(x, y, width, height, message);
	}

	/** The left mouse button went down on it. */
	abstract void press(double x, double y);

	/** @return whether the key did something */
	abstract boolean type(int key);

	static boolean isConfirmation(final int key) {
		return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
	}

	static boolean isSelection(final int key) {
		return isConfirmation(key) || key == GLFW.GLFW_KEY_SPACE;
	}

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
