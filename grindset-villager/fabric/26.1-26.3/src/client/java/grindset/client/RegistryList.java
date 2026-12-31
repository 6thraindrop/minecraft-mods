package grindset.client;

import grindset.registry.Seller;
import grindset.registry.TradeRow;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

/** 등록소의 거래 목록. 주민별 보기에서는 주민마다 이름 줄이 함께 나온다. */
class RegistryList extends AbstractScrollArea {
	static final int ROW_HEIGHT = 18;
	private static final int COST_A = 4;
	private static final int COST_B = 40;
	private static final int ARROW = 64;
	private static final int RESULT = 80;
	private static final int REMOVE_WIDTH = 14;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int FAINT_TEXT = 0xFFB0B0B0;
	private static final int DISCOUNT_TEXT = 0xFF80FF80;
	private static final int EXPENSIVE_TEXT = 0xFFFFA080;
	private static final int BACKGROUND = 0xFF2A2A2A;
	private static final int ROW = 0xFF4A4A4A;
	private static final int ROW_HIGHLIGHT = 0xFF5C6670;
	private static final int ROW_SELECTED = 0xFF3F6B46;
	private static final int HEADER = 0xFF33302A;
	private final Actions actions;
	private List<Line> lines = List.of();
	private @Nullable UUID selectedVillager;
	private int selectedOffer;

	interface Actions {
		/** 거래를 클릭하거나 화살표로 골랐다. */
		default void select(final TradeRow row) {
		}

		void trade(TradeRow row, boolean many);

		void remove(UUID villager);

		/** 거래에 마우스를 올렸을 때 맨 아래에 보이는 조작 안내. */
		default Component hint() {
			return Component.translatable("gui.grindset_villager.shortcuts");
		}
	}

	/** 목록의 한 줄. 이름 줄이면 {@code seller}만, 거래 줄이면 {@code row}만 있다. */
	record Line(@Nullable Seller seller, int number, @Nullable TradeRow row) {
		static Line of(final TradeRow row) {
			return new Line(null, 0, row);
		}
	}

	RegistryList(final int x, final int y, final int width, final int height, final Actions actions) {
		super(x, y, width, height, Component.translatable("merchant.trades"), AbstractScrollArea.defaultSettings(ROW_HEIGHT));
		this.actions = actions;
	}

	void setLines(final List<Line> lines) {
		this.lines = lines;
		this.refreshScrollAmount();
	}

	/** 창 크기가 바뀌어 목록을 새로 만들 때 고른 거래를 이어 간다. */
	void copyStateFrom(final @Nullable RegistryList old) {
		if (old != null) {
			this.selectedVillager = old.selectedVillager;
			this.selectedOffer = old.selectedOffer;
		}
	}

	@Nullable TradeRow selected() {
		for (Line line : this.lines) {
			if (this.isSelected(line)) {
				return line.row;
			}
		}

		return null;
	}

	private boolean isSelected(final Line line) {
		return line.row != null && this.selectedVillager != null && line.row.contains(this.selectedVillager, this.selectedOffer);
	}

	private void select(final TradeRow row) {
		this.mark(row);
		this.actions.select(row);
	}

	/** 알리지 않고 고른 거래만 바꿔 보여 준다. */
	void mark(final @Nullable TradeRow row) {
		this.selectedVillager = row == null ? null : row.best().villager();
		this.selectedOffer = row == null ? 0 : row.best().index();
	}

	@Override
	protected int contentHeight() {
		return this.lines.size() * ROW_HEIGHT;
	}

	private int rowRight() {
		return this.scrollable() ? this.scrollBarX() - 2 : this.getRight();
	}

	private int lineTop(final int index) {
		return this.getY() + index * ROW_HEIGHT - (int)this.scrollAmount();
	}

	private int lineAt(final double x, final double y) {
		if (!this.isMouseOver(x, y) || x >= this.rowRight()) {
			return -1;
		}

		int index = (int)((y - this.getY() + (int)this.scrollAmount()) / ROW_HEIGHT);
		return index < this.lines.size() ? index : -1;
	}

	private boolean isOverRemove(final Line line, final double x) {
		return line.seller != null && x >= this.rowRight() - REMOVE_WIDTH;
	}

	// ---- 그리기 ----

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		Font font = Minecraft.getInstance().font;
		int hovered = this.isHovered() ? this.lineAt(mouseX, mouseY) : -1;
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), BACKGROUND);
		graphics.enableScissor(this.getX(), this.getY(), this.getRight(), this.getBottom());
		for (int i = 0; i < this.lines.size(); i++) {
			int top = this.lineTop(i);
			if (top + ROW_HEIGHT > this.getY() && top < this.getBottom()) {
				Line line = this.lines.get(i);
				if (line.seller != null) {
					this.extractSeller(graphics, font, line.seller, line.number, top);
				} else if (line.row != null) {
					this.extractTrade(graphics, font, line.row, top, this.isSelected(line) ? ROW_SELECTED : i == hovered ? ROW_HIGHLIGHT : ROW);
				}
			}
		}

		graphics.disableScissor();
		this.extractScrollbar(graphics, mouseX, mouseY);
		if (hovered >= 0) {
			this.extractTooltip(graphics, font, this.lines.get(hovered), mouseX, mouseY);
		}
	}

	private void extractSeller(final GuiGraphicsExtractor graphics, final Font font, final Seller seller, final int number, final int top) {
		int right = this.rowRight();
		graphics.fill(this.getX(), top, right, top + ROW_HEIGHT - 1, HEADER);
		graphics.text(font, "×", right - REMOVE_WIDTH + 4, top + 5, EXPENSIVE_TEXT);
		Component info = seller.state() == Seller.State.READY
			? Component.translatable("merchant.level." + seller.level())
			: Component.translatable("gui.grindset_villager.registry.state." + seller.state().name().toLowerCase(java.util.Locale.ROOT));
		int infoLeft = right - REMOVE_WIDTH - 4 - font.width(info);
		graphics.text(font, info, infoLeft, top + 5, seller.state() == Seller.State.READY ? FAINT_TEXT : EXPENSIVE_TEXT);
		graphics.enableScissor(this.getX(), top, infoLeft - 4, top + ROW_HEIGHT);
		graphics.text(font, Component.translatable("gui.grindset_villager.registry.seller", number, seller.name()), this.getX() + 4, top + 5, TEXT);
		graphics.disableScissor();
	}

	private void extractTrade(final GuiGraphicsExtractor graphics, final Font font, final TradeRow row, final int top, final int color) {
		int left = this.getX();
		int right = this.rowRight();
		MerchantOffer offer = row.best().offer();
		boolean soldOut = offer.isOutOfStock();
		graphics.fill(left, top, right, top + ROW_HEIGHT - 1, color);

		int cost = offer.getCostA().getCount();
		int baseCost = offer.getBaseCostA().getCount();
		graphics.fakeItem(offer.getCostA(), left + COST_A, top);
		graphics.text(font, Integer.toString(cost), left + COST_A + 18, top + 5, cost < baseCost ? DISCOUNT_TEXT : cost > baseCost ? EXPENSIVE_TEXT : TEXT);
		if (!offer.getCostB().isEmpty()) {
			graphics.fakeItem(offer.getCostB(), left + COST_B, top);
			graphics.itemDecorations(font, offer.getCostB(), left + COST_B, top);
		}

		graphics.text(font, soldOut ? "×" : "→", left + ARROW, top + 5, soldOut ? EXPENSIVE_TEXT : TEXT);
		graphics.fakeItem(offer.getResult(), left + RESULT, top);
		graphics.itemDecorations(font, offer.getResult(), left + RESULT, top);

		Component stock = soldOut
			? Component.translatable("gui.grindset_villager.registry.sold_out")
			: Component.translatable("gui.grindset_villager.registry.stock", row.stock());
		int stockLeft = right - 4 - font.width(stock);
		graphics.text(font, stock, stockLeft, top + 5, soldOut ? EXPENSIVE_TEXT : FAINT_TEXT);
		graphics.enableScissor(left + RESULT + 20, top, stockLeft - 4, top + ROW_HEIGHT);
		graphics.text(font, offer.getResult().getHoverName(), left + RESULT + 20, top + 5, TEXT);
		graphics.disableScissor();
	}

	private void extractTooltip(final GuiGraphicsExtractor graphics, final Font font, final Line line, final int x, final int y) {
		if (this.isOverRemove(line, x)) {
			graphics.setTooltipForNextFrame(Component.translatable("gui.grindset_villager.registry.remove"), x, y);
		} else if (line.row != null) {
			MerchantOffer offer = line.row.best().offer();
			int column = x - this.getX();
			ItemStack pointed = column >= COST_A && column < COST_B ? offer.getCostA()
				: column >= COST_B && column < ARROW ? offer.getCostB()
				: column >= RESULT ? offer.getResult()
				: ItemStack.EMPTY;
			List<Component> texts = pointed.isEmpty() ? new ArrayList<>() : new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), pointed));
			if (line.row.parts().size() > 1) {
				texts.add(Component.translatable("gui.grindset_villager.registry.sellers", line.row.parts().size()).withStyle(ChatFormatting.GRAY));
			}

			texts.add(this.actions.hint().copy().withStyle(ChatFormatting.GRAY));
			graphics.setComponentTooltipForNextFrame(font, texts, x, y);
		}
	}

	// ---- 조작 ----

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (!this.isActive() || !this.isMouseOver(event.x(), event.y())) {
			return false;
		}

		int index = this.lineAt(event.x(), event.y());
		if (!this.updateScrolling(event) && index >= 0 && this.isValidClickButton(event.buttonInfo())) {
			Line line = this.lines.get(index);
			if (line.row != null) {
				this.playDownSound(Minecraft.getInstance().getSoundManager());
				this.select(line.row);
				boolean many = Minecraft.getInstance().hasShiftDown();
				if (many || Minecraft.getInstance().hasControlDown()) {
					this.actions.trade(line.row, many);
				}
			} else if (line.seller != null && this.isOverRemove(line, event.x())) {
				this.playDownSound(Minecraft.getInstance().getSoundManager());
				this.actions.remove(line.seller.id());
			}
		}

		return true;
	}

	/** 위아래 화살표로 고른 거래를 옮긴다. */
	@Override
	public boolean keyPressed(final KeyEvent event) {
		int step = event.isDown() ? 1 : event.isUp() ? -1 : 0;
		if (!this.isActive() || step == 0) {
			return false;
		}

		int current = -1;
		for (int i = 0; i < this.lines.size(); i++) {
			if (this.isSelected(this.lines.get(i))) {
				current = i;
			}
		}

		int target = current < 0 && step < 0 ? -1 : current + step;
		while (target >= 0 && target < this.lines.size() && this.lines.get(target).row == null) {
			target += step;
		}

		if (target < 0 || target >= this.lines.size()) {
			return false;
		}

		this.select(this.lines.get(target).row);
		int top = target * ROW_HEIGHT;
		this.setScrollAmount(Math.clamp(this.scrollAmount(), Math.max(0, top + ROW_HEIGHT - this.getHeight()), top));
		return true;
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.getMessage());
		TradeRow row = this.selected();
		if (row != null) {
			MerchantOffer offer = row.best().offer();
			output.add(NarratedElementType.POSITION, Component.translatable("narration.trade_offer.one_cost", countAndItem(offer.getCostA()), countAndItem(offer.getResult())));
		}
	}

	private static Component countAndItem(final ItemStack stack) {
		return Component.translatable("narration.count_and_item", stack.getCount(), stack.getHoverName());
	}
}
