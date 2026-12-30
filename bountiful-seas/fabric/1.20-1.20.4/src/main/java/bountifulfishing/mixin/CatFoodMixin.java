package bountifulfishing.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 이 버전의 고양이와 오실롯은 먹는 것이 코드에 적혀 있어서, 뒤 버전처럼 태그를 보게 한다. */
@Mixin({Cat.class, Ocelot.class})
abstract class CatFoodMixin {
	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Ingredient;of([Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/crafting/Ingredient;"))
	private static Ingredient bountifulFishing$eatEveryFish(final Ingredient vanilla) {
		return Ingredient.of(TagKey.create(Registries.ITEM, new ResourceLocation("cat_food")));
	}
}
