package beaconteleport.client;

import beaconteleport.TeleportSettings;
import beaconteleport.network.BeaconListPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** The scrollable list of destinations. Clicking a row (or Enter on the marked one) teleports. */
public class BeaconListWidget extends AbstractScrollArea {
	private static final int ROW_HEIGHT = 15;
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

	public BeaconListWidget(final int x, final int y, final int width, final int height, final Consumer<GlobalPos> onSelect) {
		super(x, y, width, height, Component.translatable("beaconteleport.tab.teleport"), AbstractScrollArea.defaultSettings(ROW_HEIGHT));
		this.onSelect = onSelect;
	}

	public void setBeacons(final BeaconListPayload payload) {
		this.beacons = payload.beacons();
		this.showXpCost = payload.settings().cost() == TeleportSettings.CostType.XP;
		this.keyboardRow = Math.clamp(this.keyboardRow, 0, Math.max(0, this.beacons.size() - 1));
		this.refreshScrollAmount();
	}

	@Override
	protected int contentHeight() {
		return this.beacons.size() * ROW_HEIGHT;
	}

	private int rowRight() {
		return this.scrollable() ? this.scrollBarX() - 2 : this.getRight();
	}

	private int rowTop(final int row) {
		return this.getY() + row * ROW_HEIGHT - (int)this.scrollAmount();
	}

	/** @return the row at this position, or -1 */
	private int rowAt(final double x, final double y) {
		if (!this.areCoordinatesInRectangle(x, y) || x >= this.rowRight()) {
			return -1;
		}

		int row = (int)((y - this.getY() + (int)this.scrollAmount()) / ROW_HEIGHT);
		return row < this.beacons.size() ? row : -1;
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics) {
		Font font = Minecraft.getInstance().font;
		int hovered = this.isHovered() ? this.rowAt(graphics.mouseX(), graphics.mouseY()) : -1;
		int marked = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard() ? this.keyboardRow : hovered;
		graphics.enableScissor(this.getX(), this.getY(), this.getRight(), this.getBottom());

		for (int row = 0; row < this.beacons.size(); row++) {
			int top = this.rowTop(row);
			if (top + ROW_HEIGHT > this.getY() && top < this.getBottom()) {
				this.extractRow(graphics, font, this.beacons.get(row), top, row == marked);
			}
		}

		graphics.disableScissor();
		this.extractScrollbar(graphics);
		if (hovered >= 0) {
			this.handleCursor(graphics);
			graphics.setComponentTooltipForNextFrame(font, this.tooltip(this.beacons.get(hovered)), graphics.mouseX(), graphics.mouseY());
		}
	}

	private void extractRow(final GuiGraphicsExtractor graphics, final Font font, final BeaconListPayload.Entry beacon, final int top, final boolean marked) {
		int right = this.rowRight();
		int textY = top + 3;
		graphics.fill(this.getX(), top, right, top + ROW_HEIGHT - 1, marked ? ROW_HIGHLIGHT_COLOR : ROW_COLOR);

		int infoRight = right - 4;
		if (this.showXpCost) {
			Component cost = Component.translatable("beaconteleport.levels", beacon.xpCost());
			infoRight -= font.width(cost);
			graphics.text(font, cost, infoRight, textY, this.canAfford(beacon) ? XP_COLOR : XP_MISSING_COLOR);
			infoRight -= 6;
		}

		Component place = isHere(beacon.pos().dimension()) ? formatDistance(beacon.distance()) : dimensionName(beacon.pos().dimension());
		infoRight -= font.width(place);
		graphics.text(font, place, infoRight, textY, INFO_COLOR);

		int nameLeft = this.getX() + 4;
		graphics.enableScissor(nameLeft, top, infoRight - 4, top + ROW_HEIGHT);
		graphics.text(font, displayName(beacon), nameLeft, textY, TEXT_COLOR);
		graphics.disableScissor();
	}

	private boolean canAfford(final BeaconListPayload.Entry beacon) {
		var player = Minecraft.getInstance().player;
		return player.hasInfiniteMaterials() || player.experienceLevel >= beacon.xpCost();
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
		Identifier id = dimension.identifier();
		return Component.translatableWithFallback("beaconteleport.dimension." + id.getNamespace() + "." + id.getPath(), id.toString());
	}

	private static boolean isHere(final ResourceKey<Level> dimension) {
		return Minecraft.getInstance().level.dimension().equals(dimension);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (!this.isActive() || !this.isMouseOver(event.x(), event.y())) {
			return false;
		}

		int row = this.rowAt(event.x(), event.y());
		if (!this.updateScrolling(event) && row >= 0 && this.isValidClickButton(event.buttonInfo())) {
			this.select(row);
		}

		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (!this.isActive() || this.beacons.isEmpty()) {
			return false;
		}

		if (event.isSelection()) {
			this.select(this.keyboardRow);
			return true;
		}

		int target = this.keyboardRow + (event.isDown() ? 1 : event.isUp() ? -1 : 0);
		// At either end the arrow key is left to the screen, which moves on to the next widget.
		if (target == this.keyboardRow || target < 0 || target >= this.beacons.size()) {
			return false;
		}

		this.keyboardRow = target;
		int top = target * ROW_HEIGHT;
		this.setScrollAmount(Math.clamp(this.scrollAmount(), Math.max(0, top + ROW_HEIGHT - this.getHeight()), top));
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
