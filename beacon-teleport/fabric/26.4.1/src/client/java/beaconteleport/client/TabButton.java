package beaconteleport.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A tab on the left edge of the beacon window, drawn with the vanilla advancement tab sprites. */
public class TabButton extends AbstractButton {
	public static final int WIDTH = 32;
	public static final int HEIGHT = 28;
	/** How far the tab reaches into the window, so that the selected tab joins it without a border. */
	public static final int OVERLAP = 4;
	private final ItemStack icon;
	private final String sprite;
	private final BooleanSupplier selected;
	private final Runnable onSelect;

	public TabButton(final int x, final int y, final BeaconTabs.Tab tab, final BooleanSupplier selected, final Runnable onSelect) {
		super(x, y, WIDTH, HEIGHT, tab.title());
		this.icon = tab.icon();
		this.sprite = tab.ordinal() == 0 ? "advancements/tab_left_top" : "advancements/tab_left_middle";
		this.selected = selected;
		this.onSelect = onSelect;
		this.setTooltip(Tooltip.create(tab.title()));
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.onSelect.run();
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor graphics) {
		Identifier location = Identifier.withDefaultNamespace(this.selected.getAsBoolean() ? this.sprite + "_selected" : this.sprite);
		graphics.blitSprite(GuiPipeline.TEXTURED, location, this.getX(), this.getY(), WIDTH, HEIGHT);
		graphics.item(this.icon, this.getX() + 10, this.getY() + 6);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
