package bountifulcrops.cooking.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** 가방 여는 키로도 닫히고, 뒤에 종이를 까는 화면. */
abstract class BookScreen extends Screen {
	private static final MethodHandle OLD_PRESSED = OldKeys.original(MethodHandles.lookup(), Screen.class);

	BookScreen(final Component title) {
		super(title);
	}

	/** 글과 단추보다 먼저 그리는 바탕. */
	abstract void paper(GuiGraphics graphics);

	@Override
	public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		this.paper(graphics);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		return this.closeIf(this.minecraft.options.keyInventory.matches(event));
	}

	/** 1.21.8까지의 모양. */
	public boolean method_25404(final int key, final int scanCode, final int modifiers) {
		try {
			if ((boolean)OLD_PRESSED.invoke(this, key, scanCode, modifiers)) {
				return true;
			}
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
		return this.closeIf(OldKeys.matches(this.minecraft.options.keyInventory, key, scanCode));
	}

	private boolean closeIf(final boolean wanted) {
		if (wanted) {
			this.onClose();
		}
		return wanted;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
