package cointrade;

import cointrade.mixin.MerchantMenuAccessor;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * 거래 하나를 여러 번 되풀이한다. 한 번 한 번은 플레이어가 결과 칸을 Shift+클릭한 것과 같은 길을 거치므로
 * 재고, 경험치, 평판, 통계가 손으로 거래한 것과 똑같이 계산된다.
 */
public final class BulkTrade {
	private static final int RESULT_SLOT = 2;

	private BulkTrade() {
	}

	public static void handle(final ServerPlayer player, final BulkTradePayload payload) {
		if (!(player.containerMenu instanceof MerchantMenu menu) || menu.containerId != payload.containerId() || player.isSpectator() || !menu.stillValid(player)) {
			return;
		}

		run(player, menu, payload.offer(), payload.many() ? Integer.MAX_VALUE : 1);
		// 클라이언트는 이 거래를 미리 계산하지 않으므로 재고와 칸을 모두 다시 알려 준다
		Merchant trader = ((MerchantMenuAccessor)menu).coinTrade$trader();
		int level = trader instanceof Villager villager ? villager.getVillagerData().level() : 1;
		player.sendMerchantOffers(menu.containerId, menu.getOffers(), level, trader.getVillagerXp(), trader.showProgressBar(), trader.canRestock());
		menu.broadcastFullState();
	}

	/** 재료, 재고, 빈칸 중 하나가 떨어지거나 {@code limit}번이 될 때까지 거래하고, 거래한 횟수를 돌려준다. */
	public static int run(final ServerPlayer player, final MerchantMenu menu, final int index, final int limit) {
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

			boolean chosen = ((MerchantMenuAccessor)menu).coinTrade$container().getActiveOffer() == offer;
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
		boolean wallet = Purse.hasWallet(player.getInventory());
		List<ItemStack> incoming = List.of(
				offer.getResult(),
				rest(menu.getSlot(0).getItem(), offer.getCostA()),
				rest(menu.getSlot(1).getItem(), offer.getCostB())
			)
			.stream()
			.filter(stack -> !stack.isEmpty() && !(wallet && Coin.of(stack) != null))
			.toList();
		return Room.fits(player.getInventory(), incoming);
	}

	private static ItemStack rest(final ItemStack paid, final ItemStack price) {
		return paid.copyWithCount(paid.getCount() - price.getCount());
	}
}
