package grindset.registry;

import grindset.money.Money;
import grindset.mixin.VillagerAccessor;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jspecify.annotations.Nullable;

/**
 * 등록된 주민들과 한 화면에서 거래한다. 거래할 때마다 그 주민의 거래 화면을 잠깐 연 것처럼 처리하므로
 * 값, 재고, 경험치, 평판이 직접 찾아가 거래한 것과 같다.
 */
public final class RegistryTrade {
	private RegistryTrade() {
	}

	/** 명단의 주민 모두를 이 플레이어가 낼 값으로 보여 준다. 플레이어가 없으면 할인하지 않은 값이다. */
	public static List<Seller> view(final ServerLevel level, final GlobalPos registry, final @Nullable ServerPlayer player) {
		return RegistryBook.get(level.getServer()).members(registry).stream().map(member -> {
			Villager villager = find(level, member.id());
			if (villager == null) {
				return new Seller(member.id(), member.name(), member.level(), Seller.State.ABSENT, new MerchantOffers());
			}

			Seller.State state = state(villager, registry);
			MerchantOffers offers = state == Seller.State.READY ? offersFor(villager, player) : new MerchantOffers();
			return new Seller(member.id(), villager.getDisplayName(), villager.getVillagerData().level(), state, offers);
		}).toList();
	}

	private static @Nullable Villager find(final ServerLevel level, final UUID id) {
		return level.getEntity(id) instanceof Villager villager && villager.isAlive() ? villager : null;
	}

	/** 등록소에서 거래할 수 있는 거리에 있는 주민. */
	public static @Nullable Villager findNear(final ServerLevel level, final GlobalPos registry, final UUID id) {
		Villager villager = find(level, id);
		return villager != null && SimpleLife.isNear(villager, registry.pos()) ? villager : null;
	}

	private static Seller.State state(final Villager villager, final GlobalPos registry) {
		if (!SimpleLife.isNear(villager, registry.pos())) {
			return Seller.State.FAR;
		}

		return villager.isTrading() ? Seller.State.BUSY : Seller.State.READY;
	}

	/** 평판과 마을의 영웅 할인은 사람마다 달라서, 계산해 복사한 뒤 원래대로 돌려놓는다. */
	private static MerchantOffers offersFor(final Villager villager, final @Nullable ServerPlayer player) {
		((VillagerAccessor)villager).grindset$resetSpecialPrices();
		if (player != null) {
			((VillagerAccessor)villager).grindset$updateSpecialPrices(player);
		}

		MerchantOffers offers = villager.getOffers().copy();
		((VillagerAccessor)villager).grindset$resetSpecialPrices();
		return offers;
	}

	/** 거래한 횟수를 돌려준다. 재료나 자리가 떨어지면 멈추고, 품절되면 다음으로 싼 주민과 이어서 한다. */
	public static int trade(final ServerLevel level, final GlobalPos registry, final ServerPlayer player, final RegistryTradePayload payload) {
		List<Seller> sellers = view(level, registry, player);
		List<TradeRow> rows = payload.merged()
			? TradeRow.merge(sellers)
			: sellers.stream().flatMap(seller -> TradeRow.of(seller).stream()).toList();
		TradeRow row = rows.stream().filter(candidate -> candidate.contains(payload.villager(), payload.offer())).findFirst().orElse(null);
		if (row == null || Money.price(row.best().offer()) > payload.shownPrice()) {
			return 0;
		}

		int traded = 0;
		for (TradeRow.Part part : row.parts()) {
			Villager villager = find(level, part.villager());
			if (part.offer().isOutOfStock() || villager == null || villager.isTrading()) {
				continue;
			}

			MerchantOffer offer = villager.getOffers().get(part.index());
			traded += tradeWith(villager, player, part.index(), payload.many() ? Integer.MAX_VALUE : 1);
			if (!payload.many() || !offer.isOutOfStock()) {
				break;
			}
		}

		return traded;
	}

	private static int tradeWith(final Villager villager, final ServerPlayer player, final int index, final int limit) {
		((VillagerAccessor)villager).grindset$updateSpecialPrices(player);
		villager.setTradingPlayer(player);
		MerchantMenu menu = new MerchantMenu(0, player.getInventory(), villager);
		try {
			return TradeLoop.run(player, menu, index, limit);
		} finally {
			// 남은 재료를 돌려주고 주민을 놓아준다
			menu.removed(player);
			((VillagerAccessor)villager).grindset$resetSpecialPrices();
		}
	}
}
