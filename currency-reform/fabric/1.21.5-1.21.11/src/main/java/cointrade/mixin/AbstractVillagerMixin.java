package cointrade.mixin;

import cointrade.Game;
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
 * 주민과 떠돌이 상인의 거래를 게임 규칙에 맞는 값으로 바꾼다. 모드를 넣기 전부터 있던 거래도 바뀐다.
 * 거래 목록을 새로 불러왔거나, 새 거래가 늘었거나, 규칙이나 아이템의 가치가 바뀌었을 때, 처음 거래를 꺼내 볼 때 한 번만 한다.
 */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@Unique
	private @Nullable MerchantOffers coinTrade$checked;
	@Unique
	private int coinTrade$checkedSize;
	@Unique
	private boolean coinTrade$checkedRule;
	@Unique
	private @Nullable ItemValues coinTrade$checkedValues;

	@Inject(method = "getOffers", at = @At("RETURN"))
	private void coinTrade$useRulePrices(final CallbackInfoReturnable<MerchantOffers> info) {
		MerchantOffers offers = info.getReturnValue();
		// 1.21.1까지는 클라이언트도 주민을 누를 때 빈 거래 목록을 만들어 본다
		if (!(Game.level((AbstractVillager)(Object)this) instanceof ServerLevel level)) {
			return;
		}

		boolean balanced = TradeRules.BALANCED_TRADES.get(level);
		if (offers != this.coinTrade$checked || offers.size() != this.coinTrade$checkedSize || balanced != this.coinTrade$checkedRule || this.coinTrade$checkedValues != ItemValues.current()) {
			this.coinTrade$checked = offers;
			this.coinTrade$checkedSize = offers.size();
			this.coinTrade$checkedRule = balanced;
			this.coinTrade$checkedValues = ItemValues.current();
			offers.forEach(offer -> Balance.apply(offer, balanced));
		}
	}
}
