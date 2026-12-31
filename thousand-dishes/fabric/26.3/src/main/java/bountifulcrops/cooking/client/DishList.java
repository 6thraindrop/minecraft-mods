package bountifulcrops.cooking.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 요리 목록. 지금 만들 수 있는 요리가 밝은 글씨로 먼저 나온다. */
class DishList extends AbstractScrollArea {
	private static final int ROW_HEIGHT = 18;
	private static final int BACKGROUND = 0xFF2A2A2A;
	private static final int ROW = 0xFF3C3C3C;
	private static final int ROW_READY = 0xFF4E4E4E;
	private static final int ROW_HIGHLIGHT = 0xFF5C6670;
	private static final int ROW_SELECTED = 0xFF3F6B46;
	private static final int READY_TEXT = 0xFFFFFFFF;
	private static final int MISSING_TEXT = 0xFF9A9A9A;
	private final List<Dish> dishes;
	private final Listener listener;
	private final Set<Dish> ready = new HashSet<>();
	private List<Dish> shown;
	private Set<Item> items = Set.of();
	private String search = "";
	private String country = Dish.ALL;
	private @Nullable Dish selected;

	interface Listener {
		void click(Dish dish, boolean ready);
	}

	DishList(final int x, final int y, final int width, final int height, final List<Dish> dishes, final Listener listener) {
		super(x, y, width, height, Panel.text("recipes"), AbstractScrollArea.defaultSettings(ROW_HEIGHT));
		this.dishes = dishes;
		this.shown = dishes;
		this.listener = listener;
	}

	/** 가진 아이템의 종류가 바뀌었을 때만 다시 따진다. */
	void setItems(final Stream<ItemStack> stacks) {
		Set<Item> now = new HashSet<>();
		stacks.filter(stack -> !stack.isEmpty()).forEach(stack -> now.add(stack.getItem()));
		if (!now.equals(this.items)) {
			this.items = now;
			this.ready.clear();
			this.dishes.stream().filter(dish -> dish.canMakeFrom(now)).forEach(this.ready::add);
			this.arrange();
		}
	}

	void setSearch(final String text) {
		String wanted = text.strip().toLowerCase(Locale.ROOT);
		if (!wanted.equals(this.search)) {
			this.search = wanted;
			this.arrange();
			this.setScrollAmount(0.0);
		}
	}

	void setCountry(final String wanted) {
		if (!wanted.equals(this.country)) {
			this.country = wanted;
			this.arrange();
			this.setScrollAmount(0.0);
		}
	}

	private void arrange() {
		List<Dish> first = new ArrayList<>();
		List<Dish> rest = new ArrayList<>();
		for (Dish dish : this.dishes) {
			if ((this.country.equals(Dish.ALL) || this.country.equals(dish.country())) && dish.name().getString().toLowerCase(Locale.ROOT).contains(this.search)) {
				(this.ready.contains(dish) ? first : rest).add(dish);
			}
		}
		first.addAll(rest);
		this.shown = first;
		this.refreshScrollAmount();
	}

	void select(final @Nullable Dish dish) {
		this.selected = dish;
	}

	/** 창 크기가 바뀌면 목록을 새로 만들므로 조리법으로 견준다. */
	private boolean isSelected(final Dish dish) {
		return this.selected != null && this.selected.holder().equals(dish.holder());
	}

	boolean has(final Item item) {
		return this.items.contains(item);
	}

	@Override
	protected int contentHeight() {
		return this.shown.size() * ROW_HEIGHT;
	}

	private int rowRight() {
		return this.scrollable() ? this.scrollBarX() - 2 : this.getRight();
	}

	private @Nullable Dish dishAt(final double x, final double y) {
		if (x < this.getX() || x >= this.rowRight() || y < this.getY() || y >= this.getBottom()) {
			return null;
		}
		int index = (int)((y - this.getY() + (int)this.scrollAmount()) / ROW_HEIGHT);
		return index < this.shown.size() ? this.shown.get(index) : null;
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		Font font = Minecraft.getInstance().font;
		Dish hovered = this.isHovered() ? this.dishAt(mouseX, mouseY) : null;
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), BACKGROUND);
		graphics.enableScissor(this.getX(), this.getY(), this.rowRight(), this.getBottom());
		int first = (int)this.scrollAmount() / ROW_HEIGHT;
		for (int i = first; i < this.shown.size(); i++) {
			int top = this.getY() + i * ROW_HEIGHT - (int)this.scrollAmount();
			if (top >= this.getBottom()) {
				break;
			}
			Dish dish = this.shown.get(i);
			boolean ready = this.ready.contains(dish);
			graphics.fill(this.getX(), top, this.rowRight(), top + ROW_HEIGHT - 1, this.isSelected(dish) ? ROW_SELECTED : dish == hovered ? ROW_HIGHLIGHT : ready ? ROW_READY : ROW);
			graphics.fakeItem(dish.icon(), this.getX() + 2, top);
			int width = this.rowRight() - this.getX() - 23;
			// 자리보다 긴 이름은 끝을 …로 줄인다. 전체 이름은 마우스를 올리면 나온다
			graphics.text(font, font.width(dish.name()) <= width ? dish.name().getVisualOrderText() : ComponentRenderUtils.clipText(dish.name(), font, width), this.getX() + 21, top + 5, ready || this.isSelected(dish) ? READY_TEXT : MISSING_TEXT, false);
		}
		graphics.disableScissor();
		if (this.shown.isEmpty()) {
			graphics.centeredText(font, Panel.text("nothing"), this.getX() + this.getWidth() / 2, this.getY() + 8, MISSING_TEXT);
		}
		this.extractScrollbar(graphics, mouseX, mouseY);
		if (hovered != null) {
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), hovered.icon()));
			hovered.recipe().ingredients().forEach(ingredient -> lines.add(Component.literal("- ").append(Dish.name(ingredient)).withStyle(ChatFormatting.GRAY)));
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (!this.isActive() || !this.isMouseOver(event.x(), event.y())) {
			return false;
		}
		Dish dish = this.dishAt(event.x(), event.y());
		if (!this.updateScrolling(event) && dish != null && this.isValidClickButton(event.buttonInfo())) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.listener.click(dish, this.ready.contains(dish));
		}
		return true;
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.getMessage());
		if (this.selected != null) {
			output.add(NarratedElementType.POSITION, this.selected.name());
		}
	}
}
