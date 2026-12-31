package grindset.client;

import grindset.registry.Seller;
import grindset.registry.TradeRow;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** 등록소의 거래 목록. 주민별 보기에서는 주민마다 이름 줄이 함께 나온다. */
class RegistryList extends Control {
	static final int ROW_HEIGHT = 18;
	private static final int COST_A = 4;
	private static final int COST_B = 40;
	private static final int ARROW = 64;
	private static final int RESULT = 80;
	private static final int REMOVE_WIDTH = 14;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int MIN_SCROLLER_HEIGHT = 32;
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
	private double scrollAmount;
	/** 마우스로 스크롤 막대를 잡은 자리. 잡지 않았으면 NaN이다. */
	private double heldAt = Double.NaN;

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
		super(x, y, width, height, Component.translatable("merchant.trades"));
		this.actions = actions;
	}

	void setLines(final List<Line> lines) {
		this.lines = lines;
		this.setScrollAmount(this.scrollAmount);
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

	private int bottom() {
		return this.getY() + this.getHeight();
	}

	private int maxScrollAmount() {
		return Math.max(0, this.lines.size() * ROW_HEIGHT - this.getHeight());
	}

	private void setScrollAmount(final double amount) {
		this.scrollAmount = Mth.clamp(amount, 0.0, (double)this.maxScrollAmount());
	}

	private boolean scrollable() {
		return this.maxScrollAmount() > 0;
	}

	private int scrollBarX() {
		return this.getX() + this.getWidth() - SCROLLBAR_WIDTH;
	}

	private int scrollerHeight() {
		return Math.max(MIN_SCROLLER_HEIGHT, this.getHeight() * this.getHeight() / (this.lines.size() * ROW_HEIGHT));
	}

	private int rowRight() {
		return this.scrollable() ? this.scrollBarX() - 2 : this.getX() + this.getWidth();
	}

	private int lineTop(final int index) {
		return this.getY() + index * ROW_HEIGHT - (int)this.scrollAmount;
	}

	private int lineAt(final double x, final double y) {
		if (!this.isMouseOver(x, y) || x >= this.rowRight()) {
			return -1;
		}

		int index = (int)((y - this.getY() + (int)this.scrollAmount) / ROW_HEIGHT);
		return index < this.lines.size() ? index : -1;
	}

	private boolean isOverRemove(final Line line, final double x) {
		return line.seller != null && x >= this.rowRight() - REMOVE_WIDTH;
	}

	// ---- 그리기 ----

	@Override
	protected void renderWidget(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		this.dragScrollbar(mouseY);
		Font font = Minecraft.getInstance().font;
		int hovered = this.isHovered() ? this.lineAt(mouseX, mouseY) : -1;
		graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.bottom(), BACKGROUND);
		graphics.enableScissor(this.getX(), this.getY(), this.getX() + this.getWidth(), this.bottom());
		for (int i = 0; i < this.lines.size(); i++) {
			int top = this.lineTop(i);
			if (top + ROW_HEIGHT > this.getY() && top < this.bottom()) {
				Line line = this.lines.get(i);
				if (line.seller != null) {
					this.renderSeller(graphics, font, line.seller, line.number, top);
				} else if (line.row != null) {
					this.renderTrade(graphics, font, line.row, top, this.isSelected(line) ? ROW_SELECTED : i == hovered ? ROW_HIGHLIGHT : ROW);
				}
			}
		}

		graphics.disableScissor();
		this.renderScrollbar(graphics);
		if (hovered >= 0) {
			this.renderTooltip(graphics, font, this.lines.get(hovered), mouseX, mouseY);
		}
	}

	private void renderScrollbar(final GuiGraphics graphics) {
		if (this.scrollable()) {
			int left = this.scrollBarX();
			int height = this.scrollerHeight();
			int top = this.getY() + (int)this.scrollAmount * (this.getHeight() - height) / this.maxScrollAmount();
			graphics.fill(left, this.getY(), left + SCROLLBAR_WIDTH, this.bottom(), 0xFF000000);
			graphics.fill(left, top, left + SCROLLBAR_WIDTH, top + height, 0xFF808080);
			graphics.fill(left, top, left + SCROLLBAR_WIDTH - 1, top + height - 1, 0xFFC0C0C0);
		}
	}

	private void renderSeller(final GuiGraphics graphics, final Font font, final Seller seller, final int number, final int top) {
		int right = this.rowRight();
		graphics.fill(this.getX(), top, right, top + ROW_HEIGHT - 1, HEADER);
		Draw.text(graphics, font, Component.literal("×"), right - REMOVE_WIDTH + 4, top + 5, EXPENSIVE_TEXT, true);
		Component info = seller.state() == Seller.State.READY
			? Component.translatable("merchant.level." + seller.level())
			: Component.translatable("gui.grindset_villager.registry.state." + seller.state().name().toLowerCase(java.util.Locale.ROOT));
		int infoLeft = right - REMOVE_WIDTH - 4 - font.width(info);
		Draw.text(graphics, font, info, infoLeft, top + 5, seller.state() == Seller.State.READY ? FAINT_TEXT : EXPENSIVE_TEXT, true);
		graphics.enableScissor(this.getX(), top, infoLeft - 4, top + ROW_HEIGHT);
		Draw.text(graphics, font, Component.translatable("gui.grindset_villager.registry.seller", number, seller.name()), this.getX() + 4, top + 5, TEXT, true);
		graphics.disableScissor();
	}

	private void renderTrade(final GuiGraphics graphics, final Font font, final TradeRow row, final int top, final int color) {
		int left = this.getX();
		int right = this.rowRight();
		MerchantOffer offer = row.best().offer();
		boolean soldOut = offer.isOutOfStock();
		graphics.fill(left, top, right, top + ROW_HEIGHT - 1, color);

		int cost = offer.getCostA().getCount();
		int baseCost = offer.getBaseCostA().getCount();
		graphics.renderFakeItem(offer.getCostA(), left + COST_A, top);
		Draw.text(graphics, font, Component.literal(Integer.toString(cost)), left + COST_A + 18, top + 5, cost < baseCost ? DISCOUNT_TEXT : cost > baseCost ? EXPENSIVE_TEXT : TEXT, true);
		if (!offer.getCostB().isEmpty()) {
			graphics.renderFakeItem(offer.getCostB(), left + COST_B, top);
			graphics.renderItemDecorations(font, offer.getCostB(), left + COST_B, top);
		}

		Draw.text(graphics, font, Component.literal(soldOut ? "×" : "→"), left + ARROW, top + 5, soldOut ? EXPENSIVE_TEXT : TEXT, true);
		graphics.renderFakeItem(offer.getResult(), left + RESULT, top);
		graphics.renderItemDecorations(font, offer.getResult(), left + RESULT, top);

		Component stock = soldOut
			? Component.translatable("gui.grindset_villager.registry.sold_out")
			: Component.translatable("gui.grindset_villager.registry.stock", row.stock());
		int stockLeft = right - 4 - font.width(stock);
		Draw.text(graphics, font, stock, stockLeft, top + 5, soldOut ? EXPENSIVE_TEXT : FAINT_TEXT, true);
		graphics.enableScissor(left + RESULT + 20, top, stockLeft - 4, top + ROW_HEIGHT);
		Draw.text(graphics, font, offer.getResult().getHoverName(), left + RESULT + 20, top + 5, TEXT, true);
		graphics.disableScissor();
	}

	private void renderTooltip(final GuiGraphics graphics, final Font font, final Line line, final int x, final int y) {
		if (this.isOverRemove(line, x)) {
			Draw.tooltip(graphics, font, List.of(Component.translatable("gui.grindset_villager.registry.remove")), x, y);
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
			Draw.tooltip(graphics, font, texts, x, y);
		}
	}

	// ---- 조작 ----

	@Override
	void press(final double x, final double y) {
		int index = this.lineAt(x, y);
		if (index < 0) {
			if (this.scrollable() && x >= this.scrollBarX()) {
				this.heldAt = y;
			}

			return;
		}

		Line line = this.lines.get(index);
		if (line.row != null) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.select(line.row);
			boolean many = Keys.shift();
			if (many || Keys.control()) {
				this.actions.trade(line.row, many);
			}
		} else if (line.seller != null && this.isOverRemove(line, x)) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.actions.remove(line.seller.id());
		}
	}

	/** 마우스 버튼을 직접 확인한다. 1.21.8까지는 마우스를 끌어도 화면이 목록에 알려 주지 않는다. */
	private void dragScrollbar(final int mouseY) {
		if (!Double.isNaN(this.heldAt)) {
			if (this.scrollable() && Minecraft.getInstance().mouseHandler.isLeftPressed()) {
				this.setScrollAmount(this.scrollAmount + (mouseY - this.heldAt) * this.maxScrollAmount() / (this.getHeight() - this.scrollerHeight()));
				this.heldAt = Mth.clamp(mouseY, this.getY(), this.bottom());
			} else {
				this.heldAt = Double.NaN;
			}
		}
	}

	/** 목록 위에서 휠을 굴렸으면 참. */
	boolean scroll(final double x, final double y, final double amount) {
		if (this.isMouseOver(x, y)) {
			this.setScrollAmount(this.scrollAmount - amount * ROW_HEIGHT);
			return true;
		}

		return false;
	}

	/** 위아래 화살표로 고른 거래를 옮긴다. */
	@Override
	boolean type(final int key) {
		int step = key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0;
		if (step == 0) {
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
		this.setScrollAmount(Mth.clamp(this.scrollAmount, (double)Math.max(0, top + ROW_HEIGHT - this.getHeight()), (double)top));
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
