package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookingRecipe;
import bountifulcrops.cooking.Food;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * 화면에 보여 줄 요리나 중간 재료 하나와 그 조리법.
 *
 * @param food 빵 같은 바닐라 음식이면 비어 있다
 */
record Dish(Optional<Food> food, ItemStack icon, RecipeHolder<CookingRecipe> holder) {
	/** 나라를 가리지 않을 때. */
	static final String ALL = "all";
	/** 나라를 정하지 않은 요리들. */
	static final String OTHER = "other";

	/** 서버가 보내 준 조리법이 있는 것만. 바닐라 음식이 먼저 나오고, 나머지는 요리.csv의 순서대로다. */
	static List<Dish> all(final Minecraft client) {
		Map<Item, RecipeHolder<CookingRecipe>> recipes = new HashMap<>();
		if (client.level != null) {
			client.level.recipeAccess().getSynchronizedRecipes().getAllOfType(BountifulCooking.COOKING)
				.forEach(holder -> recipes.put(holder.value().result().typeHolder().value(), holder));
		}
		List<Dish> dishes = new ArrayList<>();
		BountifulCooking.FOODS.forEach((food, item) -> {
			RecipeHolder<CookingRecipe> recipe = recipes.remove(item);
			if (recipe != null) {
				dishes.add(new Dish(Optional.of(food), new ItemStack(item), recipe));
			}
		});
		dishes.addAll(0, recipes.entrySet().stream()
			.map(entry -> new Dish(Optional.empty(), new ItemStack(entry.getKey()), entry.getValue()))
			.sorted(Comparator.comparing(dish -> dish.holder().id().identifier().toString())).toList());
		return List.copyOf(dishes);
	}

	CookingRecipe recipe() {
		return this.holder.value();
	}

	String country() {
		return this.food.flatMap(Food::country).orElse(OTHER);
	}

	Component name() {
		return this.icon.getHoverName();
	}

	boolean canMakeFrom(final Set<Item> items) {
		return this.recipe().choose(items.stream().map(ItemStack::new).toList()).isPresent();
	}

	/** 여러 가지가 되는 재료는 1초마다 다른 것을 보여 준다. */
	static ItemStack show(final Ingredient ingredient) {
		List<Holder<Item>> items = ingredient.items().toList();
		return items.isEmpty() ? ItemStack.EMPTY : new ItemStack(items.get((int)(Util.getMillis() / 1000L % items.size())));
	}

	static Component name(final Ingredient ingredient) {
		int others = (int)ingredient.items().count() - 1;
		Component shown = show(ingredient).getHoverName();
		return others > 0 ? Panel.text("any_of", shown, others) : shown;
	}
}
