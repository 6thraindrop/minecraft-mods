package cointrade.mixin;

import cointrade.balance.Balance;
import cointrade.balance.ItemValues;
import cointrade.balance.TradeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 모드를 넣기 전부터 있던 주민과 떠돌이 상인의 거래도 게임 규칙에 맞는 값으로 바꾼다.
 * 거래 목록을 새로 불러왔거나 규칙이나 아이템의 가치가 바뀌었을 때, 처음 거래를 꺼내 볼 때 한 번만 한다.
 */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@Unique
	private @Nullable MerchantOffers coinTrade$checked;
	@Unique
	private boolean coinTrade$checkedRule;
	@Unique
	private @Nullable ItemValues coinTrade$checkedValues;

	@Inject(method = "getOffers", at = @At("RETURN"))
	private void coinTrade$useRulePrices(final CallbackInfoReturnable<MerchantOffers> info) {
		MerchantOffers offers = info.getReturnValue();
		boolean balanced = ((ServerLevel)((AbstractVillager)(Object)this).level()).getGameRules().get(TradeRules.BALANCED_TRADES);
		if (offers != this.coinTrade$checked || balanced != this.coinTrade$checkedRule || this.coinTrade$checkedValues != ItemValues.current()) {
			this.coinTrade$checked = offers;
			this.coinTrade$checkedRule = balanced;
			this.coinTrade$checkedValues = ItemValues.current();
			offers.forEach(offer -> Balance.apply(offer, balanced));
		}
	}
}
