package grindset.registry;

import grindset.money.Money;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/** 거래 목록의 한 줄. 합쳐 보기에서는 여러 주민의 같은 거래가 싼 순서로 들어 있다. */
public record TradeRow(List<Part> parts) {
	/** 주민 한 명의 거래 하나. */
	public record Part(UUID villager, int index, MerchantOffer offer) {
		private int price() {
			return Money.price(this.offer);
		}

		private int stock() {
			return Math.max(0, this.offer.getMaxUses() - this.offer.getUses());
		}
	}

	private static final Comparator<Part> CHEAPEST_IN_STOCK = Comparator.<Part, Boolean>comparing(part -> part.offer.isOutOfStock()).thenComparingInt(Part::price);

	/** 물건과 재료가 같은 거래를 한 줄로 합친다. 값(첫 재료의 개수)은 주민마다 달라도 된다. */
	public static List<TradeRow> merge(final List<Seller> sellers) {
		List<List<Part>> rows = new ArrayList<>();
		for (Part part : sellers.stream().flatMap(seller -> parts(seller).stream()).toList()) {
			rows.stream().filter(row -> isSameTrade(row.getFirst().offer, part.offer)).findFirst().orElseGet(() -> {
				List<Part> row = new ArrayList<>();
				rows.add(row);
				return row;
			}).add(part);
		}

		return sort(rows.stream().map(row -> new TradeRow(row.stream().sorted(CHEAPEST_IN_STOCK).toList())).toList());
	}

	/** 주민 한 명의 거래를 한 줄에 하나씩 보여 준다. */
	public static List<TradeRow> of(final Seller seller) {
		return sort(parts(seller).stream().map(part -> new TradeRow(List.of(part))).toList());
	}

	private static List<Part> parts(final Seller seller) {
		List<Part> parts = new ArrayList<>();
		for (int i = 0; i < seller.offers().size(); i++) {
			parts.add(new Part(seller.id(), i, seller.offers().get(i)));
		}

		return parts;
	}

	/** 품절된 거래는 맨 아래로 내린다. */
	private static List<TradeRow> sort(final List<TradeRow> rows) {
		return rows.stream().sorted(Comparator.comparing(row -> row.best().offer.isOutOfStock())).toList();
	}

	/** 물건과 재료가 같은지. 값(첫 재료의 개수)은 달라도 되고, 화폐의 종류가 달라도 같은 거래다. */
	public static boolean isSameTrade(final MerchantOffer a, final MerchantOffer b) {
		return ItemStack.matches(a.getResult(), b.getResult())
			&& (ItemStack.isSameItemSameComponents(a.getCostA(), b.getCostA()) || Money.get().isMoney(a.getCostA()) && Money.get().isMoney(b.getCostA()))
			&& ItemStack.matches(a.getCostB(), b.getCostB());
	}

	/** 다음에 거래할 주민. */
	public Part best() {
		return this.parts.getFirst();
	}

	public int stock() {
		return this.parts.stream().mapToInt(Part::stock).sum();
	}

	public boolean contains(final UUID villager, final int index) {
		return this.parts.stream().anyMatch(part -> part.index == index && part.villager.equals(villager));
	}
}
