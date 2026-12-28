package grindset.registry;

import net.minecraft.world.item.trading.MerchantOffer;

/** 모든 주민이 구현한다. */
public interface SimpleLiving {
	SimpleLife grindset$life();

	/** 플레이어 없이 거래한 것으로 치고, 나왔을 플레이어 경험치를 돌려준다. 구슬은 나오지 않는다. */
	int grindset$tradeWithMachine(MerchantOffer offer);
}
