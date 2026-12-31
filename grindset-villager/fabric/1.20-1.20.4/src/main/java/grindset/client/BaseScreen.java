package grindset.client;

import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 등록소와 자동 거래기 화면이 함께 쓰는 것. */
abstract class BaseScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	/** 1.20.2부터는 게임이 화면을 열 때 뒤를 스스로 어둡게 한다. */
	private static final boolean DARKENS_ITSELF = Stream.of(Screen.class.getMethods()).noneMatch(method -> method.getParameterCount() == 1 && (method.getName().equals("method_25420") || method.getName().equals("renderBackground")));

	protected BaseScreen(final T menu, final Inventory inventory, final Component title, final int width, final int height) {
		super(menu, inventory, title);
		this.imageWidth = width;
		this.imageHeight = height;
	}

	protected abstract RegistryList list();

	protected abstract void renderPanel(GuiGraphics graphics);

	/** 품절까지 거래하는 키를 눌렀다. 썼으면 참. */
	protected boolean tradeKeyPressed() {
		return false;
	}

	protected void tradeKeyReleased() {
	}

	/** 키 대신 마우스 버튼으로 정해 두었으면 떼는 것을 기다리지 않는다. */
	private boolean tradeByMouse() {
		boolean used = this.tradeKeyPressed();
		this.tradeKeyReleased();
		return used;
	}

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(final GuiGraphics graphics, final float partialTick, final int mouseX, final int mouseY) {
		if (!DARKENS_ITSELF) {
			this.renderBackground(graphics);
		}

		this.renderPanel(graphics);
	}

	/** 휠을 목록에 전한다. */
	@Override
	public boolean mouseScrolled(final double x, final double y, final double amount) {
		return this.list().scroll(x, y, amount);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_25401(final double x, final double y, final double scrollX, final double scrollY) {
		return this.list().scroll(x, y, scrollY);
	}

	@Override
	public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
		return Keys.matches(key, scanCode) && this.tradeKeyPressed() || super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased(final int key, final int scanCode, final int modifiers) {
		if (Keys.matches(key, scanCode)) {
			this.tradeKeyReleased();
		}

		return super.keyReleased(key, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return Keys.matchesMouse(button) && this.tradeByMouse() || super.mouseClicked(x, y, button);
	}
}
