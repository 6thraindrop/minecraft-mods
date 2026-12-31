package grindset.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** 검색 칸. */
final class SearchBox extends EditBox {
	/** 1.21.8까지 바닐라가 키를 받는 방법. */
	private static final @Nullable MethodHandle OLD_KEY_PRESSED = Keys.original(MethodHandles.lookup(), EditBox.class, "method_25404", Keys.PRESSED);

	SearchBox(final Font font, final int x, final int y, final int width, final int height, final Component name) {
		super(font, x, y, width, height, name);
	}

	/** 글자를 쓰는 중에는 인벤토리 키가 화면을 닫지 않게 한다. */
	private boolean isTyping(final int key) {
		return this.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		return super.keyPressed(event) || this.isTyping(event.key());
	}

	public boolean method_25404(final int key, final int scanCode, final int modifiers) {
		try {
			return (boolean)OLD_KEY_PRESSED.invoke(this, key, scanCode, modifiers) || this.isTyping(key);
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}
}
