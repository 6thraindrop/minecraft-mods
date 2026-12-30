package bountifulfishing.mixin;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 바닐라 아이템을 먹을 수 있게 한다. */
@Mixin(Item.class)
public interface ItemAccessor {
	@Mutable
	@Accessor
	void setFoodProperties(FoodProperties food);
}
