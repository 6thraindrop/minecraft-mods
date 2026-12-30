package bountifulfishing.mixin;

import bountifulfishing.Bait;
import bountifulfishing.BetterRodItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
abstract class FishingHookMixin {
	/** 물고기를 낚으면 미끼를 하나 쓴다. 보물이나 잡동사니에는 쓰지 않는다. */
	@ModifyExpressionValue(
		method = "retrieve",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"
		)
	)
	private ObjectArrayList<ItemStack> bountifulFishing$useBait(final ObjectArrayList<ItemStack> caught, @Local(argsOnly = true) final ItemStack rod) {
		Player player = ((FishingHook)(Object)this).getPlayerOwner();
		if (player != null && caught.stream().anyMatch(stack -> stack.is(ItemTags.FISHES))) {
			ItemStack beside = Bait.stackBeside(player, rod);
			if (Bait.of(beside) != null) {
				if (!player.getAbilities().instabuild) {
				beside.shrink(1);
			}
			}
		}
		return caught;
	}

	/** 바닐라는 손에 든 것이 기본 낚싯대일 때만 찌를 남겨 둔다. */
	@WrapOperation(method = "shouldStopFishing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
	private boolean bountifulFishing$keepBobber(final ItemStack held, final Item rod, final Operation<Boolean> original) {
		return original.call(held, rod) || held.getItem() instanceof BetterRodItem;
	}
}
