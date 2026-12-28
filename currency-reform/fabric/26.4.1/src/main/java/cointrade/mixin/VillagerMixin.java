package cointrade.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cointrade.balance.CoinOffer;
import cointrade.balance.TradeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.gamerules.GameRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 할인을 바닐라 개수로 계산하고, 재입고 횟수와 수요를 게임 규칙에 맞춘다. */
@Mixin(Villager.class)
abstract class VillagerMixin {
	@Shadow
	private int numberOfRestocksToday;
	@Shadow
	private long lastRestockGameTime;

	/** 마을의 영웅 할인은 값의 비율로 정해지므로 바닐라 개수로 계산한다. */
	@WrapOperation(
		method = "updateSpecialPrices",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/MerchantOffer;getBaseCostA()Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack coinTrade$discountVanillaCount(final MerchantOffer offer, final Operation<ItemStack> original) {
		return ((CoinOffer)offer).coinTrade$vanillaCostA();
	}

	// ---- 게임 규칙 ----

	@Unique
	private <T> T coinTrade$rule(final GameRule<T> rule) {
		return ((ServerLevel)((Villager)(Object)this).level()).getGameRules().get(rule);
	}

	@WrapMethod(method = "allowedToRestock")
	private boolean coinTrade$restockByRule(final Operation<Boolean> original) {
		int perDay = this.coinTrade$rule(TradeRules.RESTOCKS_PER_DAY);
		if (perDay == TradeRules.VANILLA_RESTOCKS) {
			return original.call();
		}

		long now = ((Villager)(Object)this).level().getGameTime();
		return this.numberOfRestocksToday == 0
			|| this.numberOfRestocksToday < perDay && now > this.lastRestockGameTime + TradeRules.restockDelay(perDay);
	}

	/** 값을 보여 주거나 거래하기 전에는 늘 여기를 지난다. */
	@Inject(method = {"resetSpecialPrices", "updateDemand"}, at = @At("TAIL"))
	private void coinTrade$forgetDemand(final CallbackInfo info) {
		Villager villager = (Villager)(Object)this;
		if (!villager.level().isClientSide() && !this.coinTrade$rule(TradeRules.DEMAND_PRICING)) {
			villager.getOffers().forEach(offer -> ((CoinOffer)offer).coinTrade$clearDemand());
		}
	}
}
