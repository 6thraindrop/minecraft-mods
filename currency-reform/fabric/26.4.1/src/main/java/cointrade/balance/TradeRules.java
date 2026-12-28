package cointrade.balance;

import cointrade.CoinVillageTrade;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** 월드마다 바꿀 수 있는 거래 규칙. */
public final class TradeRules {
	/** 켜면 {@link Balance}의 값을 쓰고, 끄면 바닐라 값을 쓴다. 이미 있는 거래도 함께 바뀐다. */
	public static final GameRule<Boolean> BALANCED_TRADES = GameRuleBuilder.forBoolean(true)
		.category(GameRuleCategory.MOBS).buildAndRegister(CoinVillageTrade.id("balanced_trades"));
	/** 끄면 많이 사고팔아도 값이 오르지 않고, 이미 오른 값도 돌아온다. */
	public static final GameRule<Boolean> DEMAND_PRICING = GameRuleBuilder.forBoolean(true)
		.category(GameRuleCategory.MOBS).buildAndRegister(CoinVillageTrade.id("demand_pricing"));
	public static final int VANILLA_RESTOCKS = 2;
	public static final GameRule<Integer> RESTOCKS_PER_DAY = GameRuleBuilder.forInteger(VANILLA_RESTOCKS).range(VANILLA_RESTOCKS, 20)
		.category(GameRuleCategory.MOBS).buildAndRegister(CoinVillageTrade.id("restocks_per_day"));

	private TradeRules() {
	}

	public static void init() {
	}

	/** 다음 재입고까지 기다릴 시간. 바닐라의 2번에서는 2400틱이고, 횟수가 늘면 그만큼 짧아진다. */
	public static long restockDelay(final int perDay) {
		return 2400L * VANILLA_RESTOCKS / perDay;
	}
}
