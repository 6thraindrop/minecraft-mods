package grindset.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** 검색 칸. */
final class SearchBox extends EditBox {
	SearchBox(final Font font, final int x, final int y, final int width, final int height, final Component name) {
		super(font, x, y, width, height, name);
	}

	/** 글자를 쓰는 중에는 인벤토리 키가 화면을 닫지 않게 한다. */
	private boolean isTyping(final int key) {
		return this.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB;
	}

	@Override
	public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
		return super.keyPressed(key, scanCode, modifiers) || this.isTyping(key);
	}
}
