package cointrade.together;

import cointrade.Coin;
import cointrade.Purse;
import cointrade.balance.Balance;
import cointrade.balance.ItemValues;
import cointrade.balance.TradeRules;
import grindset.money.Money;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/** Grindset Villager의 등록소와 자동 거래기가 에메랄드 대신 동전을 쓰게 한다. 그 모드가 있을 때만 불린다. */
public final class CoinMoney implements Money {
	private static final List<Unit> UNITS = Stream.of(Coin.GOLD, Coin.SILVER, Coin.COPPER).map(coin -> new Unit(coin.item(), coin.value)).toList();

	/** 거래 값을 바꾸는 것들. 가치표는 다시 불러올 때마다 새 객체가 된다. */
	private record Rules(boolean balanced, ItemValues values) {
	}

	@Override
	public List<Unit> units() {
		return UNITS;
	}

	@Override
	public Unit payout() {
		return UNITS.get(1);
	}

	@Override
	public long perEmerald() {
		return Coin.SILVER.value;
	}

	@Override
	public long value(final ItemStack stack) {
		return Purse.value(stack);
	}

	@Override
	public long total(final Inventory inventory) {
		return Purse.total(inventory);
	}

	@Override
	public boolean hasPurse(final Inventory inventory) {
		return Purse.hasWallet(inventory);
	}

	@Override
	public boolean deposit(final Inventory inventory, final ItemStack stack) {
		return Purse.deposit(inventory, stack);
	}

	@Override
	public Object rules(final ServerLevel level) {
		return new Rules(level.getGameRules().get(TradeRules.BALANCED_TRADES), ItemValues.current());
	}

	@Override
	public void applyRules(final MerchantOffer offer, final ServerLevel level) {
		Balance.apply(offer, level.getGameRules().get(TradeRules.BALANCED_TRADES));
	}
}
