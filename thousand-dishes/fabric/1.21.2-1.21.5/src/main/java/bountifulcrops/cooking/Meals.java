package bountifulcrops.cooking;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** 먹고 마실 수 있는 아이템. */
final class Meals {
	private Meals() {
	}

	/** 요리 하나의 아이템. */
	static Item dish(final Item.Properties properties, final Food dish) {
		FoodProperties.Builder food = new FoodProperties.Builder().nutrition(dish.nutrition()).saturationModifier(dish.saturation());
		Consumable.Builder consumable = dish.drink() ? Consumables.defaultDrink() : Consumables.defaultFood();
		dish.effect().ifPresent(kind -> {
			// 황금 사과처럼 배가 불러도 효과를 얻으려고 먹을 수 있다
			food.alwaysEdible();
			consumable.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(kind, dish.seconds() * 20)));
		});
		dish.alcohol().ifPresent(strength -> consumable.onConsume(new Alcohol.DrinkEffect(strength)));
		return new Item(properties.food(food.build(), consumable.build()));
	}

	/** 탄 음식과 이상한 음식. 조금 배부르지만 배탈이 날 수 있다. */
	static Item spoiled(final Item.Properties properties) {
		Consumable upset = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 300), 0.3F)).build();
		return new Item(properties.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build(), upset));
	}
}
