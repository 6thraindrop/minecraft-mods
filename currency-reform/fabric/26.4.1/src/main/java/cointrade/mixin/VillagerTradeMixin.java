package cointrade.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import cointrade.balance.Balance;
import cointrade.balance.TradeRules;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 주민이나 떠돌이 상인이 새 거래를 얻을 때 고친 값을 쓴다. 이미 있는 거래는 {@link AbstractVillagerMixin}이 바꾼다. */
@Mixin(VillagerTrade.class)
abstract class VillagerTradeMixin {
	@ModifyReturnValue(method = "getOffer", at = @At("RETURN"))
	private @Nullable MerchantOffer coinTrade$balance(final @Nullable MerchantOffer offer, final LootContext context) {
		return offer != null && context.getLevel().getGameRules().get(TradeRules.BALANCED_TRADES) ? Balance.adjust(offer) : offer;
	}
}
