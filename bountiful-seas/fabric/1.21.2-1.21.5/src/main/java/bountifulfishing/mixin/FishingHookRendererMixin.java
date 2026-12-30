package bountifulfishing.mixin;

import bountifulfishing.BetterRodItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHookRenderer.class)
abstract class FishingHookRendererMixin {
	/** 1.21.3까지는 손에 든 것이 기본 낚싯대일 때만 그 손에서 낚싯줄이 나오게 그린다. 1.21.4부터는 게임이 우리 낚싯대도 알아본다. */
	@WrapOperation(method = "getPlayerHandPos", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
	private boolean bountifulFishing$drawFromOurRods(final ItemStack held, final Item rod, final Operation<Boolean> original) {
		return original.call(held, rod) || held.getItem() instanceof BetterRodItem;
	}
}
