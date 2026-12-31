package cointrade.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import cointrade.balance.CoinOffer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 거래 목록을 보낼 때, 바닐라가 보낸 것 뒤에 거래마다 따로 정한 값을 이어 보낸다. */
@Mixin(MerchantOffers.class)
abstract class MerchantOffersMixin {
	@Inject(method = "writeToStream", at = @At("TAIL"))
	private void coinTrade$sendTerms(final FriendlyByteBuf output, final CallbackInfo info) {
		for (MerchantOffer offer : (MerchantOffers)(Object)this) {
			((CoinOffer)offer).coinTrade$send(output);
		}
	}

	@ModifyReturnValue(method = "createFromStream", at = @At("RETURN"))
	private static MerchantOffers coinTrade$receiveTerms(final MerchantOffers offers, final FriendlyByteBuf input) {
		for (MerchantOffer offer : offers) {
			((CoinOffer)offer).coinTrade$receive(input);
		}

		return offers;
	}
}
