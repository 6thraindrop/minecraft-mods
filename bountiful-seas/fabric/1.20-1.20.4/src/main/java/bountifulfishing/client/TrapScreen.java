package bountifulfishing.client;

import bountifulfishing.TrapMenu;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** 통발 화면. 왼쪽이 미끼, 오른쪽이 잡은 것이다. */
public class TrapScreen extends AbstractContainerScreen<TrapMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	private static final int FACE = 0xFFC6C6C6;
	private static final int LIGHT = 0xFFFFFFFF;
	private static final int DARK = 0xFF555555;
	private static final int BORDER = 0xFF000000;
	private static final int SLOT = 0xFF8B8B8B;
	private static final int SLOT_DARK = 0xFF373737;

	/** 1.20.2부터는 게임이 화면을 열 때 뒤를 스스로 어둡게 한다. */
	private static final boolean DARKENS_ITSELF = Stream.of(Screen.class.getMethods()).noneMatch(method -> method.getParameterCount() == 1 && (method.getName().equals("method_25420") || method.getName().equals("renderBackground")));

	public TrapScreen(final TrapMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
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
		int right = this.leftPos + WIDTH;
		int bottom = this.topPos + HEIGHT;
		graphics.fill(this.leftPos - 1, this.topPos - 1, right + 1, bottom + 1, BORDER);
		graphics.fill(this.leftPos, this.topPos, right, bottom, DARK);
		graphics.fill(this.leftPos, this.topPos, right - 2, bottom - 2, LIGHT);
		graphics.fill(this.leftPos + 2, this.topPos + 2, right - 2, bottom - 2, FACE);
		for (Slot slot : this.menu.slots) {
			int x = this.leftPos + slot.x;
			int y = this.topPos + slot.y;
			graphics.fill(x - 1, y - 1, x + 17, y + 17, LIGHT);
			graphics.fill(x - 1, y - 1, x + 16, y + 16, SLOT_DARK);
			graphics.fill(x, y, x + 16, y + 16, SLOT);
		}
	}
}
