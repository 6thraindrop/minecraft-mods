package cointrade;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 동전 종류. 값은 동화 개수로 센다. */
public enum Coin {
	COPPER("copper_coin", 1),
	SILVER("silver_coin", 10),
	GOLD("gold_coin", 100);

	public final String id;
	public final int value;

	Coin(final String id, final int value) {
		this.id = id;
		this.value = value;
	}

	public Item item() {
		return CoinVillageTrade.COINS.get(this);
	}

	public ItemStack stack(final int count) {
		return new ItemStack(this.item(), count);
	}

	/** 이름을 바꾼 동전처럼 따로 간직할 만한 것은 돈으로 세지 않는다. */
	public static @Nullable Coin of(final ItemStack stack) {
		if (!stack.isEmpty() && stack.getComponentsPatch().isEmpty()) {
			for (Coin coin : values()) {
				if (stack.is(coin.item())) {
					return coin;
				}
			}
		}

		return null;
	}

	/** 큰 동전부터 채웠을 때 이 동전이 몇 개인지. */
	public long countIn(final long money) {
		return switch (this) {
			case GOLD -> money / GOLD.value;
			case SILVER -> money % GOLD.value / SILVER.value;
			case COPPER -> money % SILVER.value;
		};
	}
}
