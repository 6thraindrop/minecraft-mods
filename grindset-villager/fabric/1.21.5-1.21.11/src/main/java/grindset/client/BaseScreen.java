package grindset.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;

/** 등록소와 자동 거래기 화면이 함께 쓰는 것. 1.21.9부터 클릭과 키를 객체로 받아서 두 모양이 모두 있다. 옛 모양은 게임 안의 이름이다. */
abstract class BaseScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	private static final @Nullable MethodHandle OLD_KEY_PRESSED = Keys.original(MethodHandles.lookup(), AbstractContainerScreen.class, "method_25404", Keys.PRESSED);
	private static final @Nullable MethodHandle OLD_KEY_RELEASED = Keys.original(MethodHandles.lookup(), AbstractContainerScreen.class, "method_16803", Keys.PRESSED);
	private static final @Nullable MethodHandle OLD_MOUSE_CLICKED = Keys.original(
		MethodHandles.lookup(), AbstractContainerScreen.class, "method_25402", MethodType.methodType(boolean.class, double.class, double.class, int.class)
	);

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
		this.renderPanel(graphics);
	}

	/** 휠을 목록에 전한다. */
	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		return this.list().scroll(x, y, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		return GrindsetVillagerClient.TRADE_ALL.matches(event) && this.tradeKeyPressed() || super.keyPressed(event);
	}

	public boolean method_25404(final int key, final int scanCode, final int modifiers) {
		return Keys.matches(key, scanCode) && this.tradeKeyPressed() || old(OLD_KEY_PRESSED, this, key, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased(final KeyEvent event) {
		if (GrindsetVillagerClient.TRADE_ALL.matches(event)) {
			this.tradeKeyReleased();
		}

		return super.keyReleased(event);
	}

	public boolean method_16803(final int key, final int scanCode, final int modifiers) {
		if (Keys.matches(key, scanCode)) {
			this.tradeKeyReleased();
		}

		return old(OLD_KEY_RELEASED, this, key, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		return GrindsetVillagerClient.TRADE_ALL.matchesMouse(event) && this.tradeByMouse() || super.mouseClicked(event, doubleClick);
	}

	public boolean method_25402(final double x, final double y, final int button) {
		return Keys.matchesMouse(button) && this.tradeByMouse() || old(OLD_MOUSE_CLICKED, this, x, y, button);
	}

	private static boolean old(final MethodHandle method, final Object... values) {
		try {
			return (boolean)method.invokeWithArguments(values);
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}
}
