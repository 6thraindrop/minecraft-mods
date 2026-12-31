package grindset.money;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * 주민이 받는 돈. 혼자 쓰면 에메랄드이고, 화폐를 바꾸는 모드는 {@link #ENTRYPOINT} 진입점으로 자기 돈을 알려 준다.
 * 금액은 가장 작은 단위의 개수로 센다.
 */
public interface Money {
	String ENTRYPOINT = "grindset_villager:money";

	/** 돈으로 쓰는 아이템 한 가지와 값. */
	record Unit(Item item, long value) {
		public ItemStack stack(final int count) {
			return new ItemStack(this.item, count);
		}
	}

	/** 비싼 것부터. */
	List<Unit> units();

	/** 자동 거래기가 번 돈을 깔때기로 내보낼 때 쓰는 단위. */
	Unit payout();

	/** 바닐라 거래의 에메랄드 1개에 해당하는 금액. 화폐 모드를 넣거나 뺐을 때 저장된 돈을 바꾸는 데 쓴다. */
	long perEmerald();

	/** 묶음의 값. 돈이 아니면 0이다. */
	long value(ItemStack stack);

	/** 플레이어가 가진 돈. */
	long total(Inventory inventory);

	/** 지갑처럼 인벤토리 칸을 차지하지 않고 돈을 받는 것이 있는지. */
	default boolean hasPurse(final Inventory inventory) {
		return false;
	}

	/** 돈 묶음을 지갑 같은 것에 모두 넣는다. 넣지 못하면 거짓이고 아무것도 바뀌지 않는다. */
	default boolean deposit(final Inventory inventory, final ItemStack stack) {
		return false;
	}

	/** 거래 값을 정하는 규칙의 지금 상태. 앞서 본 것과 다르면 저장해 둔 거래에 {@link #applyRules}를 부른다. */
	default Object rules(final ServerLevel level) {
		return List.of();
	}

	/** 저장해 둔 거래를 지금 규칙에 맞춘다. */
	default void applyRules(final MerchantOffer offer, final ServerLevel level) {
	}

	static Money get() {
		return Loaded.MONEY;
	}

	/** 처음 물을 때 한 번만 찾는다. */
	final class Loaded {
		private static final Money MONEY = FabricLoader.getInstance().getEntrypoints(ENTRYPOINT, Money.class).stream().findFirst().orElseGet(Emeralds::new);

		private Loaded() {
		}
	}

	default boolean isMoney(final ItemStack stack) {
		return this.value(stack) > 0;
	}

	/** 비싼 단위부터 채웠을 때 {@code unit}번째 단위가 몇 개인지. */
	default long countIn(final long money, final int unit) {
		long left = money;
		for (int i = 0; i < unit; i++) {
			left %= this.units().get(i).value();
		}

		return left / this.units().get(unit).value();
	}

	/** 비싼 단위부터 채운 묶음. */
	default List<ItemStack> stacks(final long money) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < this.units().size(); i++) {
			Unit unit = this.units().get(i);
			long left = this.countIn(money, i);
			while (left > 0) {
				ItemStack stack = unit.stack((int)Math.min(left, unit.item().getDefaultMaxStackSize()));
				left -= stack.getCount();
				stacks.add(stack);
			}
		}

		return stacks;
	}

	/** 주민끼리 견줄 첫 번째 값. 돈이면 금액이고, 물건이면 개수다. */
	static int price(final MerchantOffer offer) {
		ItemStack cost = offer.getCostA();
		long money = get().value(cost);
		return money > 0 ? (int)money : cost.getCount();
	}
}
