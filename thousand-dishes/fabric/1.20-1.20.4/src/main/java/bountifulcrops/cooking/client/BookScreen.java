package bountifulcrops.cooking.client;

import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 가방 여는 키로도 닫히고, 뒤에 종이를 까는 화면. */
abstract class BookScreen extends Screen {
	/** 1.20.2부터는 게임이 화면을 그릴 때 뒤를 스스로 어둡게 한다. */
	static final boolean DARKENS_ITSELF = Stream.of(Screen.class.getMethods()).noneMatch(method -> method.getParameterCount() == 1 && (method.getName().equals("method_25420") || method.getName().equals("renderBackground")));

	BookScreen(final Component title) {
		super(title);
	}

	/** 글과 단추보다 먼저 그리는 바탕. */
	abstract void paper(GuiGraphics graphics);

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		if (!DARKENS_ITSELF) {
			this.renderBackground(graphics);
			this.paper(graphics);
		}
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	/** 1.20.2부터의 모양. 게임이 하던 대로 뒤를 어둡게 하고 종이를 놓는다. */
	public void method_25420(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		graphics.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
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
