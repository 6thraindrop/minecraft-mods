package lightpath.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.world.item.ItemStack;

/** A tab on the left edge of the beacon window, drawn with the vanilla advancement tab sprites. */
public class TabButton extends Control {
	public static final int WIDTH = 32;
	public static final int HEIGHT = 28;
	/** How far the tab reaches into the window, so that the selected tab joins it without a border. */
	public static final int OVERLAP = 4;
	private final ItemStack icon;
	private final boolean first;
	private final BooleanSupplier selected;
	private final Runnable onSelect;

	public TabButton(final int x, final int y, final BeaconTabs.Tab tab, final BooleanSupplier selected, final Runnable onSelect) {
		super(x, y, WIDTH, HEIGHT, tab.title());
		this.icon = tab.icon();
		this.first = tab.ordinal() == 0;
		this.selected = selected;
		this.onSelect = onSelect;
		this.setTooltip(Tooltip.create(tab.title()));
	}

	@Override
	void press(final double x, final double y) {
		this.playDownSound(Minecraft.getInstance().getSoundManager());
		this.onSelect.run();
	}

	@Override
	boolean type(final int key) {
		if (isSelection(key)) {
			this.press(this.getX(), this.getY());
			return true;
		}

		return false;
	}

	@Override
	protected void renderWidget(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		Draw.tab(graphics, this.getX(), this.getY(), this.first, this.selected.getAsBoolean());
		graphics.renderItem(this.icon, this.getX() + 10, this.getY() + 6);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
