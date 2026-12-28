package cointrade.mixin;

import cointrade.Coin;
import cointrade.Purse;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 거래할 때 지갑의 돈을 쓰고, 받은 동전을 지갑에 넣는다. */
@Mixin(MerchantMenu.class)
abstract class MerchantMenuMixin {
	@Unique
	private static final int INVENTORY_START = 3;
	@Unique
	private static final int INVENTORY_END = 39;

	@Shadow
	@Final
	private Merchant trader;
	@Shadow
	@Final
	private MerchantContainer tradeContainer;

	@Unique
	private Inventory coinTrade$inventory() {
		Slot slot = ((MerchantMenu)(Object)this).getSlot(INVENTORY_START);
		return (Inventory)slot.container;
	}

	/** 거래 칸에서 인벤토리로 옮길 때만 지갑에 넣는다. 인벤토리 안에서 옮기는 것은 그대로 둔다. */
	@WrapOperation(
		method = {"quickMoveStack", "tryMoveItems"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/MerchantMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z")
	)
	private boolean coinTrade$moveIntoWallet(
		final MerchantMenu menu, final ItemStack stack, final int start, final int end, final boolean backwards, final Operation<Boolean> original
	) {
		return start == INVENTORY_START && end == INVENTORY_END && Purse.deposit(this.coinTrade$inventory(), stack)
			|| original.call(menu, stack, start, end, backwards);
	}

	/** 바닐라가 값과 같은 낱개 동전을 올린 뒤, 모자란 만큼 지갑과 다른 동전으로 채운다. */
	@Inject(method = "tryMoveItems", at = @At("TAIL"))
	private void coinTrade$payFromWallet(final int index, final CallbackInfo info) {
		MerchantMenu menu = (MerchantMenu)(Object)this;
		if (index >= 0 && index < menu.getOffers().size()) {
			MerchantOffer offer = menu.getOffers().get(index);
			this.coinTrade$fill(0, offer.getCostA());
			this.coinTrade$fill(1, offer.getCostB());
		}
	}

	@Unique
	private void coinTrade$fill(final int slot, final ItemStack price) {
		ItemStack paid = this.tradeContainer.getItem(slot);
		Coin coin = Coin.of(price);
		if (coin == null || !paid.isEmpty() && Coin.of(paid) != coin) {
			return;
		}

		Inventory inventory = this.coinTrade$inventory();
		int count = paid.getCount();
		int fromWallet = (int)Math.min(price.getMaxStackSize() - count, Purse.walletBalance(inventory) / coin.value);
		Purse.takeFromWallets(inventory, (long)fromWallet * coin.value);
		count += fromWallet;
		// 금화를 깨거나 동화를 모으는 것은 값이 모자랄 때만 한다. 거스름돈 자리는 서버가 정한다
		int missing = price.getCount() - count;
		if (missing > 0 && !this.trader.isClientSide() && Purse.take(inventory, (long)missing * coin.value)) {
			count += missing;
		}

		if (count > paid.getCount()) {
			this.tradeContainer.setItem(slot, coin.stack(count));
		}
	}
}
