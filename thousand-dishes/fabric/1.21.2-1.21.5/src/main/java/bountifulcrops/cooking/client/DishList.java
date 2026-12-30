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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 요리 목록. 지금 만들 수 있는 요리가 밝은 글씨로 먼저 나온다. */
class DishList extends ScrollList {
	private static final int ROW_HEIGHT = 18;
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
		super(x, y, width, height, ROW_HEIGHT);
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
			this.setScroll(0.0);
		}
	}

	void setCountry(final String wanted) {
		if (!wanted.equals(this.country)) {
			this.country = wanted;
			this.arrange();
			this.setScroll(0.0);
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
		this.refreshScroll();
	}

	void select(final @Nullable Dish dish) {
		this.selected = dish;
	}

	/** 창 크기가 바뀌면 목록을 새로 만들므로 조리법으로 견준다. */
	private boolean isSelected(final Dish dish) {
		return this.selected != null && this.selected.holder().id().equals(dish.holder().id());
	}

	boolean has(final Item item) {
		return this.items.contains(item);
	}

	@Override
	int rows() {
		return this.shown.size();
	}

	@Override
	void renderRow(final GuiGraphics graphics, final Font font, final int row, final int top, final boolean hovered) {
		Dish dish = this.shown.get(row);
		boolean ready = this.ready.contains(dish);
		graphics.fill(this.x, top, this.rowRight(), top + ROW_HEIGHT - 1, this.isSelected(dish) ? ROW_SELECTED : hovered ? ROW_HIGHLIGHT : ready ? ROW_READY : ROW);
		graphics.renderFakeItem(dish.icon(), this.x + 2, top);
		graphics.drawString(font, fit(font, dish.name(), this.rowRight() - this.x - 23), this.x + 21, top + 5, ready || this.isSelected(dish) ? READY_TEXT : MISSING_TEXT, false);
	}

	/** 자리보다 긴 이름은 끝을 …로 줄인다. 전체 이름은 마우스를 올리면 나온다. */
	private static FormattedCharSequence fit(final Font font, final Component name, final int width) {
		if (font.width(name) <= width) {
			return name.getVisualOrderText();
		}
		return Language.getInstance().getVisualOrder(FormattedText.composite(font.substrByWidth(name, width - font.width(CommonComponents.ELLIPSIS)), CommonComponents.ELLIPSIS));
	}

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		if (!this.visible) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		if (this.shown.isEmpty()) {
			graphics.drawCenteredString(font, Panel.text("nothing"), this.x + this.width / 2, this.y + 8, MISSING_TEXT);
		}
		int row = this.rowAt(mouseX, mouseY);
		if (row >= 0) {
			Dish hovered = this.shown.get(row);
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), hovered.icon()));
			hovered.recipe().ingredients().forEach(ingredient -> lines.add(Component.literal("- ").append(Dish.name(ingredient)).withStyle(ChatFormatting.GRAY)));
			Draw.tooltip(graphics, font, lines, mouseX, mouseY);
		}
	}

	@Override
	void clickRow(final int row) {
		Dish dish = this.shown.get(row);
		this.listener.click(dish, this.ready.contains(dish));
	}

	@Override
	public void updateNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, Panel.text("recipes"));
		if (this.selected != null) {
			output.add(NarratedElementType.POSITION, this.selected.name());
		}
	}
}
