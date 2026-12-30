package bountifulcrops.cooking.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 가방 여는 키로도 닫히고, 뒤에 종이를 까는 화면. */
abstract class BookScreen extends Screen {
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
	public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
		if (super.keyPressed(key, scanCode, modifiers)) {
			return true;
		}
		return this.closeIf(this.minecraft.options.keyInventory.matches(key, scanCode));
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
