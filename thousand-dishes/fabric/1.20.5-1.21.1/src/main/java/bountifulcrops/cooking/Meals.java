package bountifulcrops.cooking;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** 먹고 마실 수 있는 아이템. */
final class Meals extends Item {
	private final Food dish;

	private Meals(final Item.Properties properties, final Food dish) {
		super(properties);
		this.dish = dish;
	}

	/** 요리 하나의 아이템. */
	static Item dish(final Item.Properties properties, final Food dish) {
		FoodProperties.Builder food = new FoodProperties.Builder().nutrition(dish.nutrition()).saturationModifier(dish.saturation());
		// 황금 사과처럼 배가 불러도 효과를 얻으려고 먹을 수 있다
		dish.effect().ifPresent(kind -> food.alwaysEdible().effect(new MobEffectInstance(kind, dish.seconds() * 20), 1.0F));
		return new Meals(properties.food(food.build()), dish);
	}

	/** 탄 음식과 이상한 음식. 조금 배부르지만 배탈이 날 수 있다. */
	static Item spoiled(final Item.Properties properties) {
		return new Item(properties.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).effect(new MobEffectInstance(MobEffects.HUNGER, 300), 0.3F).build()));
	}

	@Override
	public UseAnim getUseAnimation(final ItemStack stack) {
		return this.dish.drink() ? UseAnim.DRINK : super.getUseAnimation(stack);
	}

	/** 다 먹었을 때도 이 소리가 난다. */
	@Override
	public SoundEvent getEatingSound() {
		return this.dish.drink() ? this.getDrinkingSound() : super.getEatingSound();
	}

	@Override
	public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity user) {
		ItemStack left = super.finishUsingItem(stack, level, user);
		if (!level.isClientSide()) {
			this.dish.alcohol().ifPresent(strength -> strength.drink(user));
		}
		return left;
	}
}
