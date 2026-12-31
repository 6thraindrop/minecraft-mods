package cointrade.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
public interface TradeOfferButtonAccessor {
	/** 보이는 버튼 가운데 몇 번째인지. */
	@Accessor("index")
	int coinTrade$index();
}
