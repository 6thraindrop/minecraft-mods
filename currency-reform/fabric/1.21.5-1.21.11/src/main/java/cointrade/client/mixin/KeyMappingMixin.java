package cointrade.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.platform.InputConstants;
import cointrade.client.CoinVillageTradeClient;
import cointrade.client.Keys;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 거래 화면에서만 듣는 키라서, 점프와 같은 Space여도 조작 설정에 겹친다고 표시하지 않고 점프를 막지도 않는다. */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {
	@Inject(method = "same", at = @At("HEAD"), cancellable = true)
	private void coinTrade$onlyInTrades(final KeyMapping other, final CallbackInfoReturnable<Boolean> info) {
		if (other == CoinVillageTradeClient.BULK_TRADE || (Object)this == CoinVillageTradeClient.BULK_TRADE) {
			info.setReturnValue(false);
		}
	}

	/** 1.21.8까지는 키 하나에 기능 하나만 적어 두어서, 우리 키가 들어가면 점프가 사라진다. 우리 키는 거래 화면이 직접 확인하므로 적지 않아도 된다. */
	@WrapWithCondition(
		method = {"<init>*", "resetMapping"},
		at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"),
		require = 0
	)
	private static boolean coinTrade$leaveKeyToOthers(final Map<Object, Object> map, final Object key, final Object value) {
		return !(key instanceof InputConstants.Key && value instanceof KeyMapping mapping && mapping.getName().equals(Keys.BULK_TRADE));
	}
}
