package lightpath.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import lightpath.TeleportSettings;
import lightpath.network.BeaconListPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.lwjgl.glfw.GLFW;

/** The scrollable list of destinations. Clicking a row (or Enter on the marked one) teleports. */
public class BeaconListWidget extends Control {
	private static final int ROW_HEIGHT = 15;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int MIN_SCROLLER_HEIGHT = 32;
	private static final int TEXT_COLOR = 0xFFE0E0E0;
	private static final int INFO_COLOR = 0xFFA0A0A0;
	private static final int XP_COLOR = 0xFF80FF20;
	private static final int XP_MISSING_COLOR = 0xFFFF6060;
	private static final int ROW_COLOR = 0xFF2E2E2E;
	private static final int ROW_HIGHLIGHT_COLOR = 0xFF4A5A66;
	private final Consumer<GlobalPos> onSelect;
	private List<BeaconListPayload.Entry> beacons = List.of();
	private boolean showXpCost;
	private int keyboardRow;
	private double scrollAmount;
	/** Where the mouse holds the scrollbar, or NaN. */
	private double heldAt = Double.NaN;

	public BeaconListWidget(final int x, final int y, final int width, final int height, final Consumer<GlobalPos> onSelect) {
		super(x, y, width, height, Component.translatable("lightpath.tab.teleport"));
		this.onSelect = onSelect;
	}

	public void setBeacons(final BeaconListPayload payload) {
		this.beacons = payload.beacons();
		this.showXpCost = payload.settings().cost() == TeleportSettings.CostType.XP;
		this.keyboardRow = Mth.clamp(this.keyboardRow, 0, Math.max(0, this.beacons.size() - 1));
		this.setScrollAmount(this.scrollAmount);
	}

	private int bottom() {
		return this.getY() + this.getHeight();
	}

	private int maxScrollAmount() {
		return Math.max(0, this.beacons.size() * ROW_HEIGHT - this.getHeight());
	}

	private void setScrollAmount(final double amount) {
		this.scrollAmount = Mth.clamp(amount, 0.0, (double)this.maxScrollAmount());
	}

	private boolean isScrollable() {
		return this.maxScrollAmount() > 0;
	}

	private int scrollbarX() {
		return this.getX() + this.getWidth() - SCROLLBAR_WIDTH;
	}

	private int scrollerHeight() {
		return Math.max(MIN_SCROLLER_HEIGHT, this.getHeight() * this.getHeight() / (this.beacons.size() * ROW_HEIGHT));
	}

	private int rowRight() {
		return this.isScrollable() ? this.scrollbarX() - 2 : this.getX() + this.getWidth();
	}

	private int rowTop(final int row) {
		return this.getY() + row * ROW_HEIGHT - (int)this.scrollAmount;
	}

	/** @return the row at this position, or -1 */
	private int rowAt(final double x, final double y) {
		if (!this.isMouseOver(x, y) || x >= this.rowRight()) {
			return -1;
		}

		int row = (int)((y - this.getY() + (int)this.scrollAmount) / ROW_HEIGHT);
		return row < this.beacons.size() ? row : -1;
	}

	@Override
	protected void renderWidget(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		this.dragScrollbar(mouseY);
		Font font = Minecraft.getInstance().font;
		int hovered = this.isHovered() ? this.rowAt(mouseX, mouseY) : -1;
		int marked = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard() ? this.keyboardRow : hovered;
		graphics.enableScissor(this.getX(), this.getY(), this.getX() + this.getWidth(), this.bottom());

		for (int row = 0; row < this.beacons.size(); row++) {
			int top = this.rowTop(row);
			if (top + ROW_HEIGHT > this.getY() && top < this.bottom()) {
				this.drawRow(graphics, font, this.beacons.get(row), top, row == marked);
			}
		}

		graphics.disableScissor();
		if (this.isScrollable()) {
			int scrollerHeight = this.scrollerHeight();
			int scrollerY = this.getY() + (int)this.scrollAmount * (this.getHeight() - scrollerHeight) / this.maxScrollAmount();
			Draw.scrollbar(graphics, this.scrollbarX(), this.getY(), SCROLLBAR_WIDTH, this.getHeight(), scrollerY, scrollerHeight);
		}

		if (hovered >= 0) {
			Draw.tooltip(graphics, font, this.tooltip(this.beacons.get(hovered)), mouseX, mouseY);
		}
	}

	private void drawRow(final GuiGraphics graphics, final Font font, final BeaconListPayload.Entry beacon, final int top, final boolean marked) {
		int right = this.rowRight();
		int textY = top + 3;
		graphics.fill(this.getX(), top, right, top + ROW_HEIGHT - 1, marked ? ROW_HIGHLIGHT_COLOR : ROW_COLOR);

		int infoRight = right - 4;
		if (this.showXpCost) {
			Component cost = Component.translatable("lightpath.levels", beacon.xpCost());
			infoRight -= font.width(cost);
			Draw.text(graphics, font, cost, infoRight, textY, this.canAfford(beacon) ? XP_COLOR : XP_MISSING_COLOR, true);
			infoRight -= 6;
		}

		Component place = isHere(beacon.pos().dimension()) ? formatDistance(beacon.distance()) : dimensionName(beacon.pos().dimension());
		infoRight -= font.width(place);
		Draw.text(graphics, font, place, infoRight, textY, INFO_COLOR, true);

		int nameLeft = this.getX() + 4;
		graphics.enableScissor(nameLeft, top, infoRight - 4, top + ROW_HEIGHT);
		Draw.text(graphics, font, displayName(beacon), nameLeft, textY, TEXT_COLOR, true);
		graphics.disableScissor();
	}

	private boolean canAfford(final BeaconListPayload.Entry beacon) {
		var player = Minecraft.getInstance().player;
		return player.getAbilities().instabuild || player.experienceLevel >= beacon.xpCost();
	}

	private List<Component> tooltip(final BeaconListPayload.Entry beacon) {
		List<Component> lines = new ArrayList<>();
		beacon.name().ifPresent(lines::add);
		lines.add(coordinates(beacon.pos().pos()).copy().withStyle(ChatFormatting.GRAY));
		lines.add(dimensionName(beacon.pos().dimension()).copy().withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private static Component displayName(final BeaconListPayload.Entry beacon) {
		return beacon.name().orElseGet(() -> coordinates(beacon.pos().pos()));
	}

	private static Component coordinates(final BlockPos pos) {
		return Component.literal("X " + pos.getX() + "  Y " + pos.getY() + "  Z " + pos.getZ());
	}

	private static Component formatDistance(final int blocks) {
		return Component.literal(blocks < 1000 ? blocks + "m" : String.format("%.1fkm", blocks / 1000.0));
	}

	private static Component dimensionName(final ResourceKey<Level> dimension) {
		ResourceLocation id = dimension.location();
		return Component.translatableWithFallback("lightpath.dimension." + id.getNamespace() + "." + id.getPath(), id.toString());
	}

	private static boolean isHere(final ResourceKey<Level> dimension) {
		return Minecraft.getInstance().level.dimension().equals(dimension);
	}

	@Override
	void press(final double x, final double y) {
		int row = this.rowAt(x, y);
		if (row >= 0) {
			this.select(row);
		} else if (this.isScrollable() && x >= this.scrollbarX()) {
			this.heldAt = y;
		}
	}

	/** Asks for the mouse button itself: up to 1.21.8 container screens keep to themselves that the mouse was dragged. */
	private void dragScrollbar(final int mouseY) {
		if (!Double.isNaN(this.heldAt)) {
			if (this.isScrollable() && Minecraft.getInstance().mouseHandler.isLeftPressed()) {
				this.setScrollAmount(this.scrollAmount + (mouseY - this.heldAt) * this.maxScrollAmount() / (this.getHeight() - this.scrollerHeight()));
				this.heldAt = Mth.clamp(mouseY, this.getY(), this.bottom());
			} else {
				this.heldAt = Double.NaN;
			}
		}
	}

	/** @return whether the mouse wheel was turned over the list */
	public boolean scroll(final double x, final double y, final double amount) {
		if (this.isMouseOver(x, y)) {
			this.setScrollAmount(this.scrollAmount - amount * ROW_HEIGHT);
			return true;
		}

		return false;
	}

	@Override
	boolean type(final int key) {
		if (this.beacons.isEmpty()) {
			return false;
		}

		if (isSelection(key)) {
			this.select(this.keyboardRow);
			return true;
		}

		int target = this.keyboardRow + (key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0);
		// At either end the arrow key is left to the screen, which moves on to the next widget.
		if (target == this.keyboardRow || target < 0 || target >= this.beacons.size()) {
			return false;
		}

		this.keyboardRow = target;
		int top = target * ROW_HEIGHT;
		this.setScrollAmount(Mth.clamp(this.scrollAmount, (double)Math.max(0, top + ROW_HEIGHT - this.getHeight()), (double)top));
		return true;
	}

	private void select(final int row) {
		this.playDownSound(Minecraft.getInstance().getSoundManager());
		this.onSelect.accept(this.beacons.get(row).pos());
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.getMessage());
		if (this.keyboardRow < this.beacons.size()) {
			output.add(NarratedElementType.POSITION, displayName(this.beacons.get(this.keyboardRow)));
		}
	}
}
