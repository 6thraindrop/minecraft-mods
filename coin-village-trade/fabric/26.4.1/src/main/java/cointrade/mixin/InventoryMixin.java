package cointrade.mixin;

import cointrade.Purse;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 줍거나 돌려받는 동전은 지갑이 있으면 지갑으로 들어간다. 지갑에서 꺼낼 때는 칸 번호를 받는 add를 써서 여기를 거치지 않는다. */
@Mixin(Inventory.class)
abstract class InventoryMixin {
	@Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
	private void coinTrade$pickUpIntoWallet(final ItemStack stack, final CallbackInfoReturnable<Boolean> info) {
		if (Purse.deposit((Inventory)(Object)this, stack)) {
			info.setReturnValue(true);
		}
	}

	@Inject(
		method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)V", at = @At("HEAD"), cancellable = true
	)
	private void coinTrade$returnIntoWallet(final ItemStack stack, final boolean sendPacket, final Prediction prediction, final CallbackInfo info) {
		if (Purse.deposit((Inventory)(Object)this, stack)) {
			info.cancel();
		}
	}
}
