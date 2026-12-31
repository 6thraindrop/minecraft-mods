package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookingRecipe;
import bountifulcrops.cooking.Food;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.Tool;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

/** 요리책. 왼쪽에서 요리를 고르면 오른쪽에 만드는 법이 나온다. */
public class CookbookScreen extends Screen {
	private static final int WIDTH = 308;
	private static final int HEIGHT = 204;
	private static final int LIST_WIDTH = 138;
	private static final int COUNTRY_TOP = 37;
	private static final int LIST_TOP = 54;
	private static final int DETAIL_LEFT = 158;
	private static final int DETAIL_WIDTH = WIDTH - DETAIL_LEFT - 8;
	/** 그림 옆에 글을 쓸 수 있는 너비. */
	private static final int NAME_WIDTH = DETAIL_WIDTH - 21;
	private static final int INGREDIENTS_TOP = 90;
	private static final int ROW_HEIGHT = 18;
	private static final int HAVE_TEXT = 0xFF207A20;
	private static final int EFFECT_TEXT = 0xFF2A3FB0;
	private static final int LINK = 0x30000000;
	private static final int TICKS_IN_MINUTE = 1200;
	/** 재료를 눌러 넘어오기 전에 보던 요리들. */
	private final Deque<Dish> before = new ArrayDeque<>();
	/** 아이템마다 그것을 만드는 요리. */
	private Map<Item, Dish> dishes = Map.of();
	/** 그리는 동안의 마우스 자리. */
	private int mouseX;
	private int mouseY;
	private String searched = "";
	private int left;
	private int top;
	private DishList list;
	private CountryList countries;
	private Button chooseCountry;
	private String country = Dish.ALL;
	private boolean choosing;
	private Button back;
	private @Nullable Dish shown;

	public CookbookScreen() {
		super(BountifulCooking.COOKBOOK.getDefaultInstance().getHoverName());
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		List<Dish> all = Dish.all(this.minecraft);
		this.dishes = all.stream().collect(Collectors.toMap(dish -> dish.icon().getItem(), Function.identity()));
		this.list = this.addRenderableWidget(new DishList(this.left + 8, this.top + LIST_TOP, LIST_WIDTH, HEIGHT - LIST_TOP - 8, all, (dish, ready) -> {
			this.before.clear();
			this.show(dish);
		}));
		EditBox search = this.addRenderableWidget(new EditBox(this.font, this.left + 8, this.top + 20, LIST_WIDTH, 14, Panel.text("search")));
		search.setHint(Panel.text("search"));
		search.setValue(this.searched);
		search.setResponder(text -> {
			this.searched = text;
			this.chooseCountries(false);
			this.list.setSearch(text);
		});
		this.countries = this.addRenderableWidget(new CountryList(this.left + 8, this.top + LIST_TOP, LIST_WIDTH, HEIGHT - LIST_TOP - 8, countries(all), wanted -> {
			this.country = wanted;
			this.chooseCountries(false);
		}));
		this.chooseCountry = this.addRenderableWidget(Button.builder(Component.empty(), button -> this.chooseCountries(!this.choosing))
			.bounds(this.left + 8, this.top + COUNTRY_TOP, LIST_WIDTH, 14).build());
		this.chooseCountries(false);
		this.back = this.addRenderableWidget(Button.builder(Panel.text("back"), button -> this.show(this.before.pop()))
			.bounds(this.left + DETAIL_LEFT, this.top + HEIGHT - 22, 50, 14).build());
		this.list.setSearch(this.searched);
		this.updateItems();
		this.show(this.shown);
	}

	/** 맨 위는 전체, 맨 아래는 나라를 정하지 않은 요리. 만들 수 있는 요리가 없는 나라는 빼 둔다. */
	private static List<CountryList.Row> countries(final List<Dish> all) {
		Map<String, Long> dishes = all.stream().collect(Collectors.groupingBy(Dish::country, Collectors.counting()));
		dishes.put(Dish.ALL, (long)all.size());
		return Stream.of(Stream.of(Dish.ALL), Food.COUNTRIES.stream(), Stream.of(Dish.OTHER)).flatMap(Function.identity())
			.filter(dishes::containsKey).map(country -> new CountryList.Row(country, dishes.get(country))).toList();
	}

	/** 요리 목록 자리에 나라 목록을 펼치거나 접는다. */
	private void chooseCountries(final boolean open) {
		this.choosing = open;
		this.countries.visible = open;
		this.list.visible = !open;
		this.countries.select(this.country);
		this.list.setCountry(this.country);
		this.chooseCountry.setMessage(Panel.text(open ? "country.choose" : "country", Panel.country(this.country)));
	}

	private void show(final @Nullable Dish dish) {
		this.shown = dish;
		this.list.select(dish);
		this.back.visible = !this.before.isEmpty();
	}

	private void updateItems() {
		Inventory inventory = this.minecraft.player.getInventory();
		this.list.setItems(IntStream.range(0, inventory.getContainerSize()).mapToObj(inventory::getItem));
	}

	@Override
	public void tick() {
		super.tick();
		this.updateItems();
	}

	/** 이 재료를 만드는 법. 만들어 쓰는 재료가 아니면 없다. */
	private @Nullable Dish recipeFor(final Ingredient ingredient) {
		return BountifulCooking.shown(ingredient).size() == 1 ? this.dishes.get(Dish.show(ingredient).getItem()) : null;
	}

	/** 마우스가 가리키는 재료의 번호. 없으면 -1이다. */
	private int ingredientAt(final double x, final double y) {
		if (this.shown == null || x < this.left + DETAIL_LEFT || x >= this.left + DETAIL_LEFT + DETAIL_WIDTH || y < this.top + INGREDIENTS_TOP) {
			return -1;
		}
		int index = (int)(y - this.top - INGREDIENTS_TOP) / ROW_HEIGHT;
		return index < this.shown.recipe().ingredients().size() ? index : -1;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int index = this.ingredientAt(event.x(), event.y());
		Dish next = index < 0 || event.button() != InputConstants.MOUSE_BUTTON_LEFT ? null : this.recipeFor(this.shown.recipe().ingredients().get(index));
		if (next == null) {
			return super.mouseClicked(event, doubleClick);
		}
		AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
		this.before.push(this.shown);
		this.show(next);
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		boolean typing = this.getFocused() instanceof EditBox box && box.canConsumeInput();
		if (super.keyPressed(event)) {
			return true;
		}
		if (!typing && this.minecraft.options.keyInventory.matches(event)) {
			this.onClose();
			return true;
		}
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	// ---- 그리기 ----

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Panel.book(graphics, this.left, this.top, WIDTH, HEIGHT, this.left + LIST_WIDTH + 12);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(this.font, this.title, this.left + 8, this.top + 7, Panel.TEXT, false);
		int x = this.left + DETAIL_LEFT;
		if (this.shown == null) {
			graphics.textWithWordWrap(this.font, Panel.text("choose"), x, this.top + 38, DETAIL_WIDTH, Panel.TEXT, false);
			return;
		}
		CookingRecipe recipe = this.shown.recipe();
		Optional<Food> food = this.shown.food();
		this.item(graphics, this.shown.icon(), x, this.top + 10);
		this.beside(graphics, this.shown.name(), x, this.top + 10, NAME_WIDTH, Panel.TEXT);
		this.item(graphics, BountifulCooking.TOOLS.get(recipe.tool()).asItem().getDefaultInstance(), x, this.top + 32);
		this.beside(graphics, BountifulCooking.TOOLS.get(recipe.tool()).getName().append(" · ").append(time(recipe)), x, this.top + 32, NAME_WIDTH, Panel.TEXT);
		Component kind = food.flatMap(Food::grade)
			.map(grade -> (Component)Panel.text(grade.getSerializedName()).copy().append(" · ").append(Panel.text("hunger", food.get().nutrition())))
			.orElseGet(() -> Panel.text(food.isPresent() ? "material" : "vanilla").copy().append(" · ").append(Panel.text("makes", recipe.result().count())));
		graphics.text(this.font, kind, x, this.top + 54, Panel.TEXT, false);
		food.flatMap(Food::effect).ifPresent(effect -> graphics.text(
			this.font, Component.translatable("tooltip." + BountifulCooking.ID + ".effect", Component.translatable(effect.value().getDescriptionId()), food.get().seconds()), x, this.top + 65, EFFECT_TEXT, false
		));
		graphics.text(this.font, Panel.text("ingredients"), x, this.top + INGREDIENTS_TOP - 11, Panel.TEXT, false);
		this.extractIngredients(graphics, recipe.ingredients(), x);
	}

	private void extractIngredients(final GuiGraphicsExtractor graphics, final List<Ingredient> ingredients, final int x) {
		int hovered = this.ingredientAt(this.mouseX, this.mouseY);
		for (int i = 0; i < ingredients.size(); i++) {
			Ingredient ingredient = ingredients.get(i);
			int y = this.top + INGREDIENTS_TOP + i * ROW_HEIGHT;
			boolean linked = this.recipeFor(ingredient) != null;
			if (linked && i == hovered) {
				graphics.fill(x, y - 1, x + DETAIL_WIDTH, y + ROW_HEIGHT - 1, LINK);
			}
			boolean have = ingredient.items().anyMatch(item -> this.list.has(item.value()));
			this.beside(graphics, Dish.name(ingredient), x, y, linked ? NAME_WIDTH - 8 : NAME_WIDTH, have ? HAVE_TEXT : Panel.TEXT);
			if (linked) {
				graphics.text(this.font, ">", x + DETAIL_WIDTH - 7, y + 4, Panel.TEXT, false);
			}
			this.item(graphics, Dish.show(ingredient), x, y);
		}
	}

	/** 그림 옆의 글. 한 줄이면 그림의 가운데 높이에 맞추고, 길면 두 줄로 나눈다. */
	private void beside(final GuiGraphicsExtractor graphics, final Component text, final int x, final int y, final int width, final int color) {
		graphics.textWithWordWrap(this.font, text, x + 21, this.font.width(text) <= width ? y + 4 : y - 1, width, color, false);
	}

	private void item(final GuiGraphicsExtractor graphics, final ItemStack stack, final int x, final int y) {
		graphics.fakeItem(stack, x, y);
		if (this.mouseX >= x && this.mouseX < x + 16 && this.mouseY >= y && this.mouseY < y + 16) {
			graphics.setComponentTooltipForNextFrame(this.font, getTooltipFromItem(this.minecraft, stack), this.mouseX, this.mouseY);
		}
	}

	private static Component time(final CookingRecipe recipe) {
		if (recipe.tool() == Tool.CUTTING_BOARD) {
			return Panel.text(recipe.byHand() ? "kneads" : "cuts", HandToolBlockEntity.CUTS);
		}
		return recipe.time() >= TICKS_IN_MINUTE ? Panel.text("minutes", recipe.time() / TICKS_IN_MINUTE) : Panel.text("seconds", recipe.time() / 20);
	}
}
