package bountifulcrops.cooking.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** 찾는 칸. 글을 쓰는 동안에는 가방을 닫는 키 같은 것이 화면에 가지 않게 한다. */
class SearchBox extends EditBox {
	private static final MethodHandle OLD_PRESSED = OldKeys.original(MethodHandles.lookup(), EditBox.class);

	SearchBox(final Font font, final int x, final int y, final int width) {
		super(font, x, y, width, 14, Panel.text("search"));
		// 색을 정하지 않으면 1.21.8까지는 입력한 글처럼 하얗게 나온다
		this.setHint(Panel.text("search").copy().withStyle(ChatFormatting.DARK_GRAY));
	}

	private boolean isTyping(final int key) {
		return this.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		return super.keyPressed(event) || this.isTyping(event.key());
	}

	/** 1.21.8까지의 모양. */
	public boolean method_25404(final int key, final int scanCode, final int modifiers) {
		try {
			return (boolean)OLD_PRESSED.invoke(this, key, scanCode, modifiers) || this.isTyping(key);
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}
}
