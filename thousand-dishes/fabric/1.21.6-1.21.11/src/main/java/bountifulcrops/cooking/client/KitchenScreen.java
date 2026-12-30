package bountifulcrops.cooking.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 도구 화면의 바탕. 버전마다 모양이 다른 함수를 여기서 받는다. */
abstract class KitchenScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	KitchenScreen(final T menu, final Inventory inventory, final Component title, final int width, final int height) {
		super(menu, inventory, title);
		this.imageWidth = width;
		this.imageHeight = height;
	}

	/** 칸과 아이템보다 먼저 그리는 바탕. */
	abstract void panel(GuiGraphics graphics, int mouseX, int mouseY);

	/** 들고 있는 아이템을 버리는 곳인지. */
	abstract boolean isOutside(double x, double y);

	@Override
	protected void renderBg(final GuiGraphics graphics, final float partialTick, final int mouseX, final int mouseY) {
		this.panel(graphics, mouseX, mouseY);
	}

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected boolean hasClickedOutside(final double x, final double y, final int left, final int top) {
		return this.isOutside(x, y);
	}

	/** 1.21.8까지의 모양. */
	protected boolean method_2381(final double x, final double y, final int left, final int top, final int button) {
		return this.isOutside(x, y);
	}
}
