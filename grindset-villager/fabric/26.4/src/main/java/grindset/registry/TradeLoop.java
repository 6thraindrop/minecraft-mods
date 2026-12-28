package grindset.registry;

import grindset.mixin.MerchantMenuAccessor;
import grindset.money.Money;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * 거래 하나를 여러 번 되풀이한다. 한 번 한 번은 플레이어가 결과 칸을 Shift+클릭한 것과 같은 길을 거치므로
 * 재고, 경험치, 평판, 통계가 손으로 거래한 것과 똑같이 계산된다.
 */
final class TradeLoop {
	private static final int RESULT_SLOT = 2;

	private TradeLoop() {
	}

	/** 재료, 재고, 빈칸 중 하나가 떨어지거나 {@code limit}번이 될 때까지 거래하고, 거래한 횟수를 돌려준다. */
	static int run(final ServerPlayer player, final MerchantMenu menu, final int index, final int limit) {
		if (index < 0 || index >= menu.getOffers().size()) {
			return 0;
		}

		MerchantOffer offer = menu.getOffers().get(index);
		menu.setSelectionHint(index);
		menu.tryMoveItems(index);
		int traded = 0;
		while (traded < limit && !offer.isOutOfStock()) {
			if (!isPaid(menu, offer)) {
				menu.tryMoveItems(index);
				if (!isPaid(menu, offer)) {
					break;
				}
			}

			boolean chosen = ((MerchantMenuAccessor)menu).grindset$container().getActiveOffer() == offer;
			if (!chosen || !hasRoom(player, menu, offer) || menu.quickMoveStack(player, RESULT_SLOT).isEmpty()) {
				break;
			}

			traded++;
		}

		if (traded > 0) {
			menu.quickMoveStack(player, 0);
			menu.quickMoveStack(player, 1);
		}

		return traded;
	}

	private static boolean isPaid(final MerchantMenu menu, final MerchantOffer offer) {
		return offer.satisfiedBy(menu.getSlot(0).getItem(), menu.getSlot(1).getItem());
	}

	/** 받을 물건과 함께, 거래 칸에 남을 재료까지 돌려받을 자리가 있어야 한다. */
	private static boolean hasRoom(final ServerPlayer player, final MerchantMenu menu, final MerchantOffer offer) {
		boolean purse = Money.get().hasPurse(player.getInventory());
		List<ItemStack> incoming = List.of(
				offer.getResult(),
				rest(menu.getSlot(0).getItem(), offer.getCostA()),
				rest(menu.getSlot(1).getItem(), offer.getCostB())
			)
			.stream()
			.filter(stack -> !stack.isEmpty() && !(purse && Money.get().isMoney(stack)))
			.toList();
		return Room.fits(player.getInventory(), incoming);
	}

	private static ItemStack rest(final ItemStack paid, final ItemStack price) {
		return paid.copyWithCount(paid.getCount() - price.getCount());
	}
}
