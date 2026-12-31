package cointrade.balance;

import cointrade.Purse;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

/** 모든 거래에 더해지는 정보. 따로 정한 값은 바닐라 개수에 비례해 계산하므로, 할인과 수요로 바뀌는 비율은 바닐라와 같다. */
public interface CoinOffer {
	/** 거래 한 번의 가장 비싼 값(동화). 금화 64개다. */
	int MOST = 6400;

	/** 할인이나 수요가 없을 때 받을 동화. 따로 정하지 않았으면 0이고, 바닐라 개수만큼 은화를 받는다. */
	int coinTrade$price();

	/** 할인하지 않는 거래인지. */
	boolean coinTrade$noDiscount();

	void coinTrade$setTerms(int price, boolean noDiscount);

	/** 고치기 전의 값과 물건. */
	record Vanilla(ItemStack cost, Optional<ItemStack> second, ItemStack result) {
		public static @Nullable Vanilla read(final CompoundTag tag) {
			return tag.isEmpty() ? null : new Vanilla(ItemStack.of(tag.getCompound("buy")), Optional.of(ItemStack.of(tag.getCompound("buyB"))).filter(stack -> !stack.isEmpty()), ItemStack.of(tag.getCompound("sell")));
		}

		public CompoundTag write() {
			CompoundTag tag = new CompoundTag();
			tag.put("buy", this.cost.save(new CompoundTag()));
			this.second.ifPresent(stack -> tag.put("buyB", stack.save(new CompoundTag())));
			tag.put("sell", this.result.save(new CompoundTag()));
			return tag;
		}
	}

	/** 값이나 물건을 바꾸고, 규칙을 끌 때 되돌리도록 처음 것을 함께 저장한다. */
	void coinTrade$change(ItemStack cost, Optional<ItemStack> second, ItemStack result);

	/** {@link #coinTrade$change}로 바꾸었으면 처음의 값과 물건, 아니면 {@code null}. */
	@Nullable Vanilla coinTrade$vanilla();

	/** 따로 정한 값, 할인 안 됨, 바꾼 값을 모두 없앤다. 재고와 수요는 그대로다. */
	void coinTrade$restore();

	/** 할인을 계산할 바닐라 개수의 첫 번째 값. */
	ItemStack coinTrade$vanillaCostA();

	void coinTrade$clearDemand();

	/** 따로 정한 값을 클라이언트에 보낸다. */
	void coinTrade$send(FriendlyByteBuf output);

	void coinTrade$receive(FriendlyByteBuf input);

	/** 주민끼리 견줄 첫 번째 값. 동전이면 금액이고, 물건이면 개수다. 같은 거래라도 은화로 받거나 금화로 받을 수 있다. */
	static int price(final MerchantOffer offer) {
		ItemStack cost = offer.getCostA();
		long money = Purse.value(cost);
		return money > 0 ? (int)money : cost.getCount();
	}
}
