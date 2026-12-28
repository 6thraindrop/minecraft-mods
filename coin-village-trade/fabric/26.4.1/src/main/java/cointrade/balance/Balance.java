package cointrade.balance;

import cointrade.Coin;
import cointrade.Purse;
import cointrade.balance.ItemValues.Bundle;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * 거래의 값을 아이템의 가치({@link ItemValues})로 계산한다. 어느 주민의 거래인지는 보지 않으므로 다른 모드가 더한 거래도 같은 값이 된다.
 * 가치를 모르는 아이템은 거래에 적힌 에메랄드 수를 가치로 본다.
 */
public final class Balance {
	/** 가치를 모르는 물건을 한 번에 이만큼 넘게 사 가면 대량 생산품으로 본다. 바닐라에서 10개 넘게 사 가던 것은 모두 동화 5개쯤으로 정했다. */
	private static final int BULK_COUNT = 10;
	private static final int BULK_PRICE = 5;
	/** 사는 값과 파는 값 가운데 하나만 알 때, 주민이 파는 값은 사 가는 값의 두 배로 본다. */
	private static final int SPREAD = 2;
	/** 이름이나 능력을 따로 붙인 특별한 물건은 보통 아이템의 가치로 세지 않는다. */
	private static final Set<DataComponentType<?>> SPECIAL = Set.of(
		DataComponents.CUSTOM_NAME, DataComponents.ITEM_NAME, DataComponents.LORE, DataComponents.CUSTOM_DATA,
		DataComponents.CUSTOM_MODEL_DATA, DataComponents.ITEM_MODEL, DataComponents.ATTRIBUTE_MODIFIERS
	);

	private Balance() {
	}

	/** 규칙이 켜져 있으면 가치로 계산한 값으로, 꺼져 있으면 원래 값으로 맞춘다. 예전에 고친 거래도 지금의 가치로 다시 맞춘다. */
	public static void apply(final MerchantOffer offer, final boolean balanced) {
		((CoinOffer)offer).coinTrade$restore();
		if (balanced) {
			adjust(offer);
		}
	}

	/** 원래 값의 거래를 가치로 계산한 값으로 바꾸어 돌려준다. */
	public static MerchantOffer adjust(final MerchantOffer offer) {
		ItemStack cost = offer.getItemCostA().itemStack();
		ItemStack second = offer.getCostB();
		ItemStack result = offer.getResult();
		if (cost.is(Coin.SILVER.item())) {
			if (!isSpecial(result)) {
				buy(offer, cost.getCount(), result);
			}
		} else if (second.is(Coin.SILVER.item())) {
			ItemValues.current().process(result).filter(bundle -> !isSpecial(result)).ifPresent(bundle -> {
				int price = Math.min(Coin.COPPER.item().getDefaultMaxStackSize(), ceil(bundle.each() * result.getCount()));
				((CoinOffer)offer).coinTrade$change(offer.getItemCostA(), Optional.of(new ItemCost(Coin.COPPER.item(), price)), result);
			});
		} else if (second.isEmpty() && result.is(Coin.SILVER.item()) && Coin.of(result) != null) {
			sell(offer, cost, result.getCount());
		}

		return offer;
	}

	/** 돈을 내고 물건을 사는 거래. */
	private static void buy(final MerchantOffer offer, final int emeralds, final ItemStack result) {
		ItemValues values = ItemValues.current();
		// 한 번만 파는 떠돌이 상인의 마법 도구는 원래 값을 그대로 둔다
		Optional<Integer> enchanted = result.isEnchanted() && offer.getMaxUses() > 1 ? values.enchantedMultiplier(result) : Optional.empty();
		Optional<Bundle> bundle = values.buy(result, result.getCount(), emeralds);
		Optional<Integer> multiplier = enchanted.or(() -> values.multiplier(result).filter(times -> result.isEnchanted() || bundle.isEmpty() || !offer.getItemCostB().isEmpty()));
		if (multiplier.isPresent()) {
			charge(offer, emeralds, emeralds * Coin.SILVER.value * multiplier.get(), result);
		} else if (result.isEnchanted() || !offer.getItemCostB().isEmpty()) {
			// 마법이나 함께 내는 재료의 값은 알 수 없다
		} else if (bundle.isPresent()) {
			int times = times(bundle.get(), result.getCount(), result.getMaxStackSize());
			charge(offer, emeralds, bundle.get().price() * times, result.copyWithCount(bundle.get().count() * times));
		} else {
			values.sell(result, result.getCount(), emeralds).ifPresent(sold -> {
				double each = sold.each() * SPREAD;
				int count = Math.max(1, Math.min(result.getCount(), (int)(CoinOffer.MOST / each)));
				charge(offer, emeralds, ceil(each * count), result.copyWithCount(count));
			});
		}
	}

	private static void charge(final MerchantOffer offer, final int emeralds, final int price, final ItemStack result) {
		CoinOffer terms = (CoinOffer)offer;
		int before = emeralds * Coin.SILVER.value;
		boolean cheaper = price < before && price % Coin.SILVER.value == 0;
		if (cheaper || result.getCount() != offer.getResult().getCount()) {
			ItemCost cost = cheaper ? new ItemCost(Coin.SILVER.item(), price / Coin.SILVER.value) : offer.getItemCostA();
			terms.coinTrade$change(cost, offer.getItemCostB(), result);
		}

		// 비싸지거나 은화로 셀 수 없는 값은 따로 정한다
		if (!cheaper && price != before) {
			terms.coinTrade$setTerms(price, false);
		}
	}

	/** 물건을 팔아 돈을 받는 거래. */
	private static void sell(final MerchantOffer offer, final ItemStack cost, final int emeralds) {
		ItemValues values = ItemValues.current();
		ItemCost item = offer.getItemCostA();
		int most = cost.getMaxStackSize();
		int count = cost.getCount();
		int pay = count >= BULK_COUNT ? emeralds * BULK_PRICE : emeralds * Coin.SILVER.value;
		boolean noDiscount = false;
		// 물병처럼 내용물을 따지는 거래에는 보통 아이템의 가치를 쓰지 않는다
		if (item.components().isEmpty()) {
			Optional<Bundle> sold = values.sell(cost, count, emeralds);
			Optional<Bundle> bought = values.buy(cost, count, emeralds);
			if (sold.isPresent()) {
				int times = times(sold.get(), count, most);
				count = sold.get().count() * times;
				pay = sold.get().price() * times;
				noDiscount = sold.get().noDiscount();
			} else if (bought.isPresent()) {
				// 주민에게 산 것을 다른 주민에게 되팔아 이득이 나지 않게 한다
				double each = bought.get().each() / SPREAD;
				count = Math.min(most, Math.max(count, ceil(1 / each)));
				if (count * each < 1) {
					return;
				}

				pay = Math.min(pay, (int)(count * each));
				noDiscount = true;
			}
		}

		CoinOffer terms = (CoinOffer)offer;
		ItemStack money = money(pay);
		if (count != cost.getCount() || Purse.value(money) != Purse.value(offer.getResult())) {
			terms.coinTrade$change(new ItemCost(item.item(), count, item.components()), Optional.empty(), money);
		}

		terms.coinTrade$setTerms(0, noDiscount);
	}

	/** 원래 거래의 개수가 몇 묶음인지. 한 칸에 놓을 수 있고 거래 한 번의 최대 가격을 넘지 않을 만큼만 센다. */
	private static int times(final Bundle bundle, final int count, final int most) {
		return Math.max(1, Math.min(count / bundle.size(), Math.min(most / bundle.count(), CoinOffer.MOST / bundle.price())));
	}

	/** 한 칸에 놓을 수 있는 동전 한 종류로 낸다. 그 동전으로 셀 수 없는 나머지는 주지 않는다. */
	private static ItemStack money(final int price) {
		int full = Coin.SILVER.item().getDefaultMaxStackSize();
		Coin coin = price > full * Coin.SILVER.value ? Coin.GOLD : price > full || price % Coin.SILVER.value == 0 ? Coin.SILVER : Coin.COPPER;
		return coin.stack(Math.min(full, price / coin.value));
	}

	private static boolean isSpecial(final ItemStack stack) {
		return SPECIAL.stream().anyMatch(type -> !stack.getComponentsPatch().isEmpty() && stack.getComponentsPatch().get(stack.getPrototype(), type) != stack.getPrototype().get(type));
	}

	private static int ceil(final double value) {
		return Math.max(1, (int)Math.ceil(value - 1.0E-6));
	}
}
